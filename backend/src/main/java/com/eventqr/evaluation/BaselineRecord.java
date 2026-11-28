package com.eventqr.evaluation;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "baseline_record")
class BaselineRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long baselineId;
    private Long eventId;
    private String verificationMethod;
    private String certificateBasis;
    private int timeSpentMin;
    private String notes;
    private Long recordedBy;
    private Instant recordedAt;

    protected BaselineRecord() {
    }

    BaselineRecord(Long eventId) {
        this.eventId = eventId;
    }

    void record(String method, String basis, int minutes, String notes, Long by, Instant at) {
        this.verificationMethod = method;
        this.certificateBasis = basis;
        this.timeSpentMin = minutes;
        this.notes = notes;
        this.recordedBy = by;
        this.recordedAt = at;
    }

    String getVerificationMethod() {
        return verificationMethod;
    }

    String getCertificateBasis() {
        return certificateBasis;
    }

    int getTimeSpentMin() {
        return timeSpentMin;
    }

    String getNotes() {
        return notes;
    }

    Instant getRecordedAt() {
        return recordedAt;
    }
}
