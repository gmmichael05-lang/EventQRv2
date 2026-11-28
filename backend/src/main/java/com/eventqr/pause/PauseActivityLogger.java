package com.eventqr.pause;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The single writer of the pause log, always inside the action's own transaction (NFR-REL-M07). */
@Service
public class PauseActivityLogger {
    private final PauseActivityLogRepository logs;
    private final TransactionLogMirror mirror;
    private final Clock clock;

    PauseActivityLogger(PauseActivityLogRepository logs, TransactionLogMirror mirror, Clock clock) {
        this.logs = logs;
        this.mirror = mirror;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public PauseActivityEntry log(Long eventId, Long registrationId, Long pauseId, Long marshalUserId, Long actorUserId,
                                  EntryType type, LogResult result, Long actionDurationMs, String detail) {
        PauseActivityEntry entry = logs.save(new PauseActivityEntry(eventId, registrationId, pauseId, marshalUserId,
                actorUserId, type, result, actionDurationMs, detail, clock.instant()));
        mirror.mirror(entry);
        return entry;
    }
}
