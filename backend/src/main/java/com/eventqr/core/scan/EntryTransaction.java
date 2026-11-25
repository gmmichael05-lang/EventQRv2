package com.eventqr.core.scan;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "entry_transaction")
public class EntryTransaction extends ScanRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long entryTransactionId;

    protected EntryTransaction() {
    }

    public EntryTransaction(Long registrationId, Long scannedBy, Instant scannedAt) {
        super(registrationId, scannedBy, scannedAt);
    }
}
