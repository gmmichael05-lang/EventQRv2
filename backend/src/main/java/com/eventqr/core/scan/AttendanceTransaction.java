package com.eventqr.core.scan;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "attendance_transaction")
class AttendanceTransaction extends ScanRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long attendanceTransactionId;

    protected AttendanceTransaction() {
    }

    AttendanceTransaction(Long registrationId, Long scannedBy, Instant scannedAt) {
        super(registrationId, scannedBy, scannedAt);
    }
}
