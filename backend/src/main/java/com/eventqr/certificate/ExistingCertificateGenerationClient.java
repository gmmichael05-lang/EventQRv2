package com.eventqr.certificate;

import com.eventqr.integration.ExistingCertificateGeneration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ExistingCertificateGenerationClient implements CertificateGenerationAdapter {
    private static final Logger log = LoggerFactory.getLogger(ExistingCertificateGenerationClient.class);
    private final ExistingCertificateGeneration generation;

    ExistingCertificateGenerationClient(ExistingCertificateGeneration generation) {
        this.generation = generation;
    }

    @Override
    public SendResult send(Long attendeeId, Long eventId, CertificateType type) {
        try {
            generation.generate(attendeeId, eventId, type.name());
            return SendResult.sent();
        } catch (RuntimeException e) {
            log.warn("Certificate generation failed for attendee {} of event {}", attendeeId, eventId, e);
            return SendResult.failed("Certificate generation failed. Try again.");
        }
    }
}
