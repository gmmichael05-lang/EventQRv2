package com.eventqr.participation;

import com.eventqr.integration.AttendanceRecordReader;
import com.eventqr.pause.PauseRecord;
import com.eventqr.pause.PauseRecordRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Sets an attendee Active once an existing entry or attendance record exists (SDD 2.1). */
@Service
public class ParticipationActivationService {
    /** What the attendee's status is, whether or not a row was written yet. */
    public record Effective(ParticipationState state, int progressPct, Instant pausedAt) {
    }

    private final ParticipationStatusRepository statuses;
    private final AttendanceRecordReader attendance;
    private final PauseRecordRepository pauses;
    private final Clock clock;

    ParticipationActivationService(ParticipationStatusRepository statuses, AttendanceRecordReader attendance,
                                   PauseRecordRepository pauses, Clock clock) {
        this.statuses = statuses;
        this.attendance = attendance;
        this.pauses = pauses;
        this.clock = clock;
    }

    /** Locks the attendee's row, creating and activating it as needed. Call inside a transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public ParticipationStatus lockAndActivate(Long registrationId) {
        statuses.createIfMissing(registrationId, clock.instant());
        ParticipationStatus status = statuses.lock(registrationId).orElseThrow();
        if (status.getStatus() == ParticipationState.NOT_STARTED) {
            attendance.firstAttendedAt(registrationId).ifPresent(at -> status.activate(at, clock.instant()));
        }
        return status;
    }

    @Transactional(readOnly = true)
    public Effective current(Long registrationId) {
        Optional<ParticipationStatus> row = statuses.findByRegistrationId(registrationId);
        Instant pausedAt = pauses.findOpen(registrationId).map(PauseRecord::getPausedAt).orElse(null);
        return effective(row.orElse(null), attendance.hasAttended(registrationId), pausedAt);
    }

    @Transactional(readOnly = true)
    public Map<Long, Effective> effectiveForEvent(Long eventId) {
        Map<Long, ParticipationStatus> rows = new HashMap<>();
        statuses.ofEvent(eventId).forEach(s -> rows.put(s.getRegistrationId(), s));
        Map<Long, Instant> attended = attendance.firstAttendedByRegistration(eventId);
        Map<Long, Instant> open = new HashMap<>();
        pauses.openOfEvent(eventId).forEach(p -> open.put(p.getRegistrationId(), p.getPausedAt()));
        return new LazyMap(rows, attended, open);
    }

    private static Effective effective(ParticipationStatus row, boolean attended, Instant pausedAt) {
        if (row != null && row.getStatus() != ParticipationState.NOT_STARTED) {
            return new Effective(row.getStatus(), row.getProgressPct(), pausedAt);
        }
        int progress = row == null ? 0 : row.getProgressPct();
        return new Effective(attended ? ParticipationState.ACTIVE : ParticipationState.NOT_STARTED, progress, null);
    }

    /** Answers for any registration of the event, including those with no row yet. */
    private static final class LazyMap extends HashMap<Long, Effective> {
        private final Map<Long, ParticipationStatus> rows;
        private final Map<Long, Instant> attended;
        private final Map<Long, Instant> open;

        LazyMap(Map<Long, ParticipationStatus> rows, Map<Long, Instant> attended, Map<Long, Instant> open) {
            this.rows = rows;
            this.attended = attended;
            this.open = open;
        }

        @Override
        public Effective get(Object key) {
            return effective(rows.get(key), attended.containsKey(key), open.get(key));
        }
    }
}
