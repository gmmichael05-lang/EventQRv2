package com.eventqr.core.scan;

import jakarta.persistence.MappedSuperclass;
import java.time.Instant;

@MappedSuperclass
public abstract class ScanRecord {
    private Long registrationId;
    private Long scannedBy;
    private Instant scannedAt;

    protected ScanRecord() {
    }

    ScanRecord(Long registrationId, Long scannedBy, Instant scannedAt) {
        this.registrationId = registrationId;
        this.scannedBy = scannedBy;
        this.scannedAt = scannedAt;
    }

    Long getRegistrationId() {
        return registrationId;
    }

    Instant getScannedAt() {
        return scannedAt;
    }
}
