package com.eventqr.core.scan;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "visit_transaction")
class VisitTransaction extends ScanRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long visitTransactionId;
    private Long scanPurposeId;

    protected VisitTransaction() {
    }

    VisitTransaction(Long registrationId, Long scanPurposeId, Long scannedBy, Instant scannedAt) {
        super(registrationId, scannedBy, scannedAt);
        this.scanPurposeId = scanPurposeId;
    }

    Long getVisitTransactionId() {
        return visitTransactionId;
    }
}
