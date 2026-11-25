package com.eventqr.core.log;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "transaction_log")
class TransactionLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;
    private Long eventId;
    private Long registrationId;
    private Long actorUserId;
    private String transactionType;
    private String result;
    private String detail;
    private Instant createdAt;

    protected TransactionLog() {
    }

    TransactionLog(Long eventId, Long registrationId, Long actorUserId, String transactionType, String result,
                   String detail, Instant createdAt) {
        this.eventId = eventId;
        this.registrationId = registrationId;
        this.actorUserId = actorUserId;
        this.transactionType = transactionType;
        this.result = result;
        this.detail = detail;
        this.createdAt = createdAt;
    }
}
