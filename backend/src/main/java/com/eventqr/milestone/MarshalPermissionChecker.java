package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.integration.UserRole;
import com.eventqr.pause.EntryType;
import com.eventqr.pause.LogResult;
import com.eventqr.pause.PauseActivityLogger;
import org.springframework.stereotype.Component;

/** NFR-SEC-M01: only an active marshal of the event may check pauses and resume. */
@Component
public class MarshalPermissionChecker {
    private final MarshalAssignmentRepository marshals;
    private final RegistrationReader registrations;
    private final PauseActivityLogger log;

    MarshalPermissionChecker(MarshalAssignmentRepository marshals, RegistrationReader registrations,
                             PauseActivityLogger log) {
        this.marshals = marshals;
        this.registrations = registrations;
        this.log = log;
    }

    public boolean isMarshal(Long userId, Long eventId) {
        return marshals.activeFor(userId, eventId).isPresent();
    }

    /**
     * Returns the active assignment, or logs the attempt and refuses it. An attendee trying to resume is flagged as a
     * possible relay (UC-M10 5a); anyone else is rejected. The caller's transaction must not roll back on refusal.
     */
    public MarshalAssignment requireMarshal(CurrentUser user, Long eventId) {
        return marshals.activeFor(user.userId(), eventId).orElseThrow(() -> {
            Long ownRegistration = user.role() == UserRole.ATTENDEE
                    ? registrations.find(eventId, user.userId()).map(r -> r.registrationId()).orElse(null) : null;
            log.log(eventId, ownRegistration, null, null, user.userId(), EntryType.UNAUTHORIZED_RESUME,
                    user.role() == UserRole.ATTENDEE ? LogResult.FLAGGED : LogResult.REJECTED, null, "Not a marshal of the event");
            return ApiException.forbidden("NOT_MARSHAL", "Only marshals of this event can check pauses and resume attendees.",
                    "Ask the organizer to assign you as a marshal.");
        });
    }
}
