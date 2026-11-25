package com.eventqr.integration;

import java.util.List;
import java.util.Optional;

public interface RegistrationReader {
    Optional<RegistrationInfo> find(Long eventId, Long attendeeId);

    /** Throws 404 REGISTRATION_NOT_FOUND. */
    RegistrationInfo require(Long registrationId);

    List<RegistrationInfo> listByEvent(Long eventId);
}
