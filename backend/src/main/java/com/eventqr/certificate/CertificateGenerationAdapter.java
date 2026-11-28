package com.eventqr.certificate;

/** Passes the decided type to the existing certificate generation (ASSUMPTION: interface only). */
public interface CertificateGenerationAdapter {
    record SendResult(boolean ok, String error) {
        public static SendResult sent() {
            return new SendResult(true, null);
        }

        public static SendResult failed(String error) {
            return new SendResult(false, error);
        }
    }

    SendResult send(Long attendeeId, Long eventId, CertificateType type);
}
