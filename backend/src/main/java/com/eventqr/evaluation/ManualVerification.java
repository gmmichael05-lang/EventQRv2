package com.eventqr.evaluation;

import com.eventqr.certificate.CertificateType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "manual_verification")
class ManualVerification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long manualId;
    private Long sampleId;
    private int manualProgressPct;
    @Enumerated(EnumType.STRING)
    private CertificateType expectedCertificateType;
    private Long enteredBy;
    private Instant enteredAt;

    protected ManualVerification() {
    }

    ManualVerification(Long sampleId) {
        this.sampleId = sampleId;
    }

    void enter(int progress, CertificateType expected, Long by, Instant at) {
        manualProgressPct = progress;
        expectedCertificateType = expected;
        enteredBy = by;
        enteredAt = at;
    }

    Long getSampleId() {
        return sampleId;
    }

    int getManualProgressPct() {
        return manualProgressPct;
    }

    CertificateType getExpectedCertificateType() {
        return expectedCertificateType;
    }
}
