package com.eventqr.pause;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.UserRole;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.participation.ParticipationActivationService;
import com.eventqr.participation.ParticipationState;
import com.eventqr.participation.ParticipationStatus;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M09: the pause takes effect at once. */
@Service
public class PauseService {
    public record PauseResultDto(ParticipationState status, Long pauseId, Instant pausedAt, int progressPct,
                                 String checkStatus, boolean alreadyPaused) {
    }

    private final EventReader events;
    private final EventAccessChecker access;
    private final MilestoneSettingsService settings;
    private final ParticipationActivationService participation;
    private final PauseRecordRepository pauses;
    private final PauseActivityLogger log;
    private final Clock clock;

    PauseService(EventReader events, EventAccessChecker access, MilestoneSettingsService settings,
                 ParticipationActivationService participation, PauseRecordRepository pauses, PauseActivityLogger log,
                 Clock clock) {
        this.events = events;
        this.access = access;
        this.settings = settings;
        this.participation = participation;
        this.pauses = pauses;
        this.log = log;
        this.clock = clock;
    }

    @Transactional
    public PauseResultDto pause(Long eventId, CurrentUser user) {
        user.require(UserRole.ATTENDEE);
        Long registrationId = access.requireOwnRegistration(user.userId(), eventId);
        EventInfo event = events.require(eventId);
        settings.requireEnabled(eventId);
        Instant now = clock.instant();
        if (event.hasEnded(now)) {
            throw ApiException.conflict("EVENT_ENDED", "The event has ended.", "There is nothing to pause.");
        }
        ParticipationStatus status = participation.lockAndActivate(registrationId);
        if (status.getStatus() == ParticipationState.PAUSED) {
            PauseRecord open = pauses.findOpen(registrationId).orElseThrow();
            return new PauseResultDto(ParticipationState.PAUSED, open.getPauseId(), open.getPausedAt(),
                    open.getProgressAtPause(), open.getCheckStatus(), true);
        }
        if (status.getStatus() == ParticipationState.NOT_STARTED) {
            throw ApiException.conflict("NOT_CHECKED_IN", "You have not checked in to this event.",
                    "Show your QR code to staff at the entrance first.");
        }
        status.pause(now);
        PauseRecord record = pauses.save(new PauseRecord(registrationId, now, status.getProgressPct()));
        log.log(eventId, registrationId, record.getPauseId(), null, user.userId(), EntryType.PAUSE, LogResult.ACCEPTED,
                null, "Requested by attendee");
        return new PauseResultDto(ParticipationState.PAUSED, record.getPauseId(), now, status.getProgressPct(),
                record.getCheckStatus(), false);
    }
}
