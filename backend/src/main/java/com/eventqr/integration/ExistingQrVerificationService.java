package com.eventqr.integration;

/** Existing EventQR UC-07. Named in SDD 4.2. */
public interface ExistingQrVerificationService {
    /** Throws 404 INVALID_QR when the code is unknown or belongs to another event. */
    RegistrationInfo verify(String qrValue, Long eventId);
}
