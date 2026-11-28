package com.eventqr.pause;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "pause_record")
public class PauseRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long pauseId;
    private Long registrationId;
    private Instant pausedAt;
    private int progressAtPause;
    private String checkStatus = "PENDING";
    private Long checkedBy;
    private Instant checkedAt;
    private Long resumedBy;
    private Instant resumedAt;
    private Long pausedDurationSec;
    private String status = "OPEN";

    protected PauseRecord() {
    }

    PauseRecord(Long registrationId, Instant pausedAt, int progressAtPause) {
        this.registrationId = registrationId;
        this.pausedAt = pausedAt;
        this.progressAtPause = progressAtPause;
    }

    void check(Long marshalUserId, Instant at) {
        checkStatus = "CHECKED";
        checkedBy = marshalUserId;
        checkedAt = at;
    }

    void resume(Long marshalUserId, Instant at) {
        status = "RESUMED";
        resumedBy = marshalUserId;
        resumedAt = at;
        pausedDurationSec = PausedDurationCalculator.seconds(pausedAt, at);
    }

    /** An attendee who never resumed keeps the pause counted until the event end (UC-M11 3a). */
    public void markNotResumed(Instant eventEnd) {
        if ("OPEN".equals(status)) {
            status = "NOT_RESUMED";
            pausedDurationSec = PausedDurationCalculator.seconds(pausedAt, eventEnd);
        }
    }

    public long durationUntil(Instant eventEnd) {
        if (pausedDurationSec != null) {
            return pausedDurationSec;
        }
        return Math.max(0, Duration.between(pausedAt, eventEnd).getSeconds());
    }

    public Long getPauseId() {
        return pauseId;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public Instant getPausedAt() {
        return pausedAt;
    }

    public int getProgressAtPause() {
        return progressAtPause;
    }

    public String getCheckStatus() {
        return checkStatus;
    }

    public Long getCheckedBy() {
        return checkedBy;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public Instant getResumedAt() {
        return resumedAt;
    }

    public Long getPausedDurationSec() {
        return pausedDurationSec;
    }

    public String getStatus() {
        return status;
    }

    public boolean isOpen() {
        return "OPEN".equals(status);
    }
}
