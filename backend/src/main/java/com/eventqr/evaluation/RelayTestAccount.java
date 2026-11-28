package com.eventqr.evaluation;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "relay_test_account")
class RelayTestAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long testAccountId;
    private Long eventId;
    private Long registrationId;
    private Long markedBy;
    private Instant markedAt;

    protected RelayTestAccount() {
    }

    RelayTestAccount(Long eventId, Long registrationId, Long markedBy, Instant markedAt) {
        this.eventId = eventId;
        this.registrationId = registrationId;
        this.markedBy = markedBy;
        this.markedAt = markedAt;
    }

    Long getRegistrationId() {
        return registrationId;
    }
}
