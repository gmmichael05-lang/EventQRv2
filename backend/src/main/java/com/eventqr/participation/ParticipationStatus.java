package com.eventqr.participation;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "participation_status")
public class ParticipationStatus {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long participationId;
    private Long registrationId;
    @Enumerated(EnumType.STRING)
    private ParticipationState status;
    private int progressPct;
    private Instant activatedAt;
    private Instant updatedAt;

    protected ParticipationStatus() {
    }

    void activate(Instant attendedAt, Instant now) {
        status = ParticipationState.ACTIVE;
        activatedAt = attendedAt;
        updatedAt = now;
    }

    public void pause(Instant now) {
        status = ParticipationState.PAUSED;
        updatedAt = now;
    }

    public void resume(Instant now) {
        status = ParticipationState.ACTIVE;
        updatedAt = now;
    }

    void progress(int pct, Instant now) {
        progressPct = pct;
        updatedAt = now;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public ParticipationState getStatus() {
        return status;
    }

    public int getProgressPct() {
        return progressPct;
    }
}
