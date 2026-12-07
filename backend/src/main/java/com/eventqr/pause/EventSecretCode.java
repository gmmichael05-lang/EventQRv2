package com.eventqr.pause;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "event_secret_code")
public class EventSecretCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codeId;
    private Long eventId;
    private String codeHash;
    private String codePlain;
    @Column(name = "is_active")
    private boolean active;
    private Long setBy;
    private Instant setAt;
    private Instant deactivatedAt;

    protected EventSecretCode() {
    }

    EventSecretCode(Long eventId, String codeHash, String codePlain, Long setBy, Instant setAt) {
        this.eventId = eventId;
        this.codeHash = codeHash;
        this.codePlain = codePlain;
        this.active = true;
        this.setBy = setBy;
        this.setAt = setAt;
    }

    void deactivate(Instant at) {
        active = false;
        deactivatedAt = at;
    }

    String getCodeHash() {
        return codeHash;
    }

    String getCodePlain() {
        return codePlain;
    }

    Instant getSetAt() {
        return setAt;
    }
}
