package com.eventqr.core.certificate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "certificate")
class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long certificateId;
    private Long registrationId;
    private String certificateNo;
    private String certificateType;
    private Instant issuedAt;

    protected Certificate() {
    }

    Certificate(Long registrationId, String certificateNo, String certificateType, Instant issuedAt) {
        this.registrationId = registrationId;
        this.certificateNo = certificateNo;
        this.certificateType = certificateType;
        this.issuedAt = issuedAt;
    }

    String getCertificateNo() {
        return certificateNo;
    }

    String getCertificateType() {
        return certificateType;
    }

    Instant getIssuedAt() {
        return issuedAt;
    }
}
