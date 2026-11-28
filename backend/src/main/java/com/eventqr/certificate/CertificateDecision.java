package com.eventqr.certificate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "certificate_decision")
public class CertificateDecision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long decisionId;
    private Long registrationId;
    @Enumerated(EnumType.STRING)
    private CertificateType certificateType;
    private int progressPct;
    private String ruleApplied;
    private Instant decidedAt;
    private Long decidedBy;
    private String sendStatus = "PENDING";
    private Instant sentAt;
    private String errorMessage;

    protected CertificateDecision() {
    }

    CertificateDecision(Long registrationId, CertificateType type, int progressPct, String ruleApplied, Long decidedBy,
                        Instant decidedAt) {
        this.registrationId = registrationId;
        this.certificateType = type;
        this.progressPct = progressPct;
        this.ruleApplied = ruleApplied;
        this.decidedBy = decidedBy;
        this.decidedAt = decidedAt;
    }

    void sent(Instant at) {
        sendStatus = "SENT";
        sentAt = at;
        errorMessage = null;
    }

    void failed(String error) {
        sendStatus = "FAILED";
        errorMessage = error;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public CertificateType getCertificateType() {
        return certificateType;
    }

    public int getProgressPct() {
        return progressPct;
    }

    public String getRuleApplied() {
        return ruleApplied;
    }

    public String getSendStatus() {
        return sendStatus;
    }
}
