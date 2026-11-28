package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import com.eventqr.pause.EntryType;
import com.eventqr.pause.LogResult;
import com.eventqr.pause.PauseActivityLogger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** NFR-SEC-M05: every attempt by a paused attendee is rejected and flagged as a possible relay. */
@Component
public class LockedAttemptHandler {
    private final PauseActivityLogger log;

    LockedAttemptHandler(PauseActivityLogger log) {
        this.log = log;
    }

    /** Logs the attempt. */
    public void flag(Long eventId, Long registrationId, Long actorUserId, String detail) {
        log.log(eventId, registrationId, null, null, actorUserId, EntryType.LOCKED_ATTEMPT, LogResult.FLAGGED, null, detail);
    }

    public ApiException reject(Long eventId, Long registrationId, Long actorUserId, String detail) {
        flag(eventId, registrationId, actorUserId, detail);
        return new ApiException(HttpStatus.LOCKED, "MILESTONES_LOCKED",
                "Milestones are locked while paused. See a marshal to resume.",
                "Ask a marshal to scan your QR code and resume you.");
    }
}
