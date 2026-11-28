package com.eventqr.milestone;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "milestone")
public class Milestone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long milestoneId;
    private Long eventId;
    private String name;
    private String description;
    @Enumerated(EnumType.STRING)
    private MilestoneType milestoneType;
    private int weightPct;
    private Instant openAt;
    private Instant closeAt;
    @Column(name = "is_graded")
    private boolean graded;
    private Integer maxScore;
    private Integer excellenceMinScorePct;
    private Long linkedScanPurposeId;
    private int displayOrder;

    protected Milestone() {
    }

    Milestone(Long eventId, int displayOrder) {
        this.eventId = eventId;
        this.displayOrder = displayOrder;
    }

    void describe(String name, String description, MilestoneType type, int weightPct, Instant openAt, Instant closeAt,
                  boolean graded, Long linkedScanPurposeId) {
        this.name = name;
        this.description = description;
        this.milestoneType = type;
        this.weightPct = weightPct;
        this.openAt = openAt;
        this.closeAt = closeAt;
        this.graded = graded;
        this.linkedScanPurposeId = linkedScanPurposeId;
        if (!graded) {
            excellenceMinScorePct = null;
        }
    }

    void maxScore(Integer maxScore) {
        this.maxScore = maxScore;
    }

    public void excellenceMinScorePct(Integer pct) {
        this.excellenceMinScorePct = pct;
    }

    public Long getMilestoneId() {
        return milestoneId;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public MilestoneType getMilestoneType() {
        return milestoneType;
    }

    public int getWeightPct() {
        return weightPct;
    }

    public Instant getOpenAt() {
        return openAt;
    }

    public Instant getCloseAt() {
        return closeAt;
    }

    public boolean isGraded() {
        return graded;
    }

    public Integer getMaxScore() {
        return maxScore;
    }

    public Integer getExcellenceMinScorePct() {
        return excellenceMinScorePct;
    }

    public Long getLinkedScanPurposeId() {
        return linkedScanPurposeId;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    /** With no window the event's own start and end apply. */
    public Instant opensAt(Instant eventStart) {
        return openAt != null ? openAt : eventStart;
    }

    public Instant closesAt(Instant eventEnd) {
        return closeAt != null ? closeAt : eventEnd;
    }
}
