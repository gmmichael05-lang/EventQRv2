package com.eventqr.pause;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** One row of the append-only PAUSE_ACTIVITY_LOG. */
@Entity
@Immutable
@Table(name = "pause_activity_log")
public class PauseActivityEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long logId;
    private Long eventId;
    private Long registrationId;
    private Long pauseId;
    private Long marshalUserId;
    private Long actorUserId;
    @Enumerated(EnumType.STRING)
    private EntryType entryType;
    @Enumerated(EnumType.STRING)
    private LogResult result;
    private Long actionDurationMs;
    private String detail;
    private Instant createdAt;

    protected PauseActivityEntry() {
    }

    PauseActivityEntry(Long eventId, Long registrationId, Long pauseId, Long marshalUserId, Long actorUserId,
                       EntryType entryType, LogResult result, Long actionDurationMs, String detail, Instant createdAt) {
        this.eventId = eventId;
        this.registrationId = registrationId;
        this.pauseId = pauseId;
        this.marshalUserId = marshalUserId;
        this.actorUserId = actorUserId;
        this.entryType = entryType;
        this.result = result;
        this.actionDurationMs = actionDurationMs;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public Long getLogId() {
        return logId;
    }

    public Long getEventId() {
        return eventId;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public Long getPauseId() {
        return pauseId;
    }

    public Long getMarshalUserId() {
        return marshalUserId;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public EntryType getEntryType() {
        return entryType;
    }

    public LogResult getResult() {
        return result;
    }

    public Long getActionDurationMs() {
        return actionDurationMs;
    }

    public String getDetail() {
        return detail;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
