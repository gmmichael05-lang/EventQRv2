package com.eventqr.core.registration;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.ExistingQrVerificationService;
import com.eventqr.integration.RegistrationInfo;
import org.springframework.stereotype.Service;

@Service
class QrVerificationService implements ExistingQrVerificationService {
    private final EventRegistrationRepository registrations;

    QrVerificationService(EventRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    @Override
    public RegistrationInfo verify(String qrValue, Long eventId) {
        // PostgreSQL text cannot hold a NUL byte, so such a code can never match.
        String value = qrValue == null || qrValue.indexOf(0) >= 0 ? "" : qrValue;
        return registrations.byQr(value, eventId)
                .orElseThrow(() -> ApiException.notFound("INVALID_QR",
                        "This QR code is not a registration of this event.",
                        "Ask the attendee to open this event's QR code and scan again."));
    }
}
