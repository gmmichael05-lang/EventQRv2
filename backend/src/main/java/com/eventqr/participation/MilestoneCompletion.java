package com.eventqr.participation;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "milestone_completion")
public class MilestoneCompletion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long completionId;
    private Long milestoneId;
    private Long registrationId;
    private Instant completedAt;
    private Integer score;
    private String submissionRef;
    private String source;
    private Long visitTransactionId;
    private boolean counted;

    protected MilestoneCompletion() {
    }

    MilestoneCompletion(Long milestoneId, Long registrationId, Instant completedAt, Integer score, String submissionRef,
                        String source, Long visitTransactionId) {
        this.milestoneId = milestoneId;
        this.registrationId = registrationId;
        this.completedAt = completedAt;
        this.score = score;
        this.submissionRef = submissionRef;
        this.source = source;
        this.visitTransactionId = visitTransactionId;
        this.counted = true;
    }

    public Long getCompletionId() {
        return completionId;
    }

    public Long getMilestoneId() {
        return milestoneId;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Integer getScore() {
        return score;
    }

    public String getSource() {
        return source;
    }

    public boolean isCounted() {
        return counted;
    }
}
