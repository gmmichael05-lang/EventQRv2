package com.eventqr.certificate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "certificate_rule")
public class CertificateRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ruleId;
    private Long eventId;
    private Integer participationThresholdPct;
    private boolean excellenceRequiresCompletion = false;
    private Long updatedBy;
    private Instant updatedAt;

    protected CertificateRule() {
    }

    CertificateRule(Long eventId) {
        this.eventId = eventId;
    }

    void update(Integer threshold, boolean requireCompletion, Long by, Instant now) {
        participationThresholdPct = threshold;
        excellenceRequiresCompletion = requireCompletion;
        updatedBy = by;
        updatedAt = now;
    }

    public Integer getParticipationThresholdPct() {
        return participationThresholdPct;
    }

    public boolean isExcellenceRequiresCompletion() {
        return excellenceRequiresCompletion;
    }
}
