package com.eventqr.integration;

import com.eventqr.core.common.ApiException;
import org.springframework.stereotype.Component;

/** Named in SDD 1.1 and 1.3. */
@Component
public class EventAccessChecker {
    private final EventReader events;
    private final RegistrationReader registrations;

    EventAccessChecker(EventReader events, RegistrationReader registrations) {
        this.events = events;
        this.registrations = registrations;
    }

    public EventInfo requireOrganizer(Long userId, Long eventId) {
        EventInfo event = events.require(eventId);
        if (!event.organizerId().equals(userId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only the organizer of this event can do this.",
                    "Ask the event's organizer.");
        }
        return event;
    }

    /** Returns the user's own registration ID for the event. */
    public Long requireOwnRegistration(Long userId, Long eventId) {
        events.require(eventId);
        return registrations.find(eventId, userId)
                .orElseThrow(() -> ApiException.forbidden("NOT_REGISTERED", "You are not registered for this event.",
                        "Register for the event first."))
                .registrationId();
    }
}
