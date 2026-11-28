package com.eventqr.evaluation;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "evaluation_metric_report")
class EvaluationMetricReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reportId;
    private Long eventId;
    private BigDecimal progressAccuracyPct;
    private BigDecimal certificateAgreementPct;
    private BigDecimal relayPreventionPct;
    private Long avgPauseCheckMs;
    private Long avgResumeMs;
    private Long generatedBy;
    private Instant generatedAt;

    protected EvaluationMetricReport() {
    }

    EvaluationMetricReport(Long eventId, BigDecimal progressAccuracyPct, BigDecimal certificateAgreementPct,
                           BigDecimal relayPreventionPct, Long avgPauseCheckMs, Long avgResumeMs, Long generatedBy,
                           Instant generatedAt) {
        this.eventId = eventId;
        this.progressAccuracyPct = progressAccuracyPct;
        this.certificateAgreementPct = certificateAgreementPct;
        this.relayPreventionPct = relayPreventionPct;
        this.avgPauseCheckMs = avgPauseCheckMs;
        this.avgResumeMs = avgResumeMs;
        this.generatedBy = generatedBy;
        this.generatedAt = generatedAt;
    }
}
