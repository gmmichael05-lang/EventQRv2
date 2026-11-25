package com.eventqr.integration;

public record RegistrationInfo(Long registrationId, Long attendeeId, Long eventId, String attendeeName,
                               String attendeeEmail) {
}
