package com.eventqr.integration;

/** The existing certificate generation: attendee ID, event ID and certificate type. */
public interface ExistingCertificateGeneration {
    /** Makes at most one certificate per registration, so it is safe to call again. */
    void generate(Long attendeeId, Long eventId, String certificateType);
}
