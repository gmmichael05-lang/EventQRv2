package com.eventqr.core.registration;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "qr_credential")
public class QrCredential {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long qrCredentialId;
    private Long registrationId;
    private String qrValue;
    private String credentialCode;
    private Instant issuedAt;

    protected QrCredential() {
    }

    public QrCredential(Long registrationId, String qrValue, String credentialCode, Instant issuedAt) {
        this.registrationId = registrationId;
        this.qrValue = qrValue;
        this.credentialCode = credentialCode;
        this.issuedAt = issuedAt;
    }

    public String getQrValue() {
        return qrValue;
    }

    public String getCredentialCode() {
        return credentialCode;
    }
}
