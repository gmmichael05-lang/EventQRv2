package com.eventqr.milestone;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "event_milestone_setting")
public class EventMilestoneSetting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long settingId;
    private Long eventId;
    private boolean milestonesEnabled;
    @Enumerated(EnumType.STRING)
    private SetStatus setStatus = SetStatus.DRAFT;
    private Long updatedBy;
    private Instant updatedAt;

    protected EventMilestoneSetting() {
    }

    EventMilestoneSetting(Long eventId, Instant now) {
        this.eventId = eventId;
        this.updatedAt = now;
    }

    void enable(boolean enabled, Long by, Instant now) {
        milestonesEnabled = enabled;
        updatedBy = by;
        updatedAt = now;
    }

    void status(SetStatus status, Instant now) {
        setStatus = status;
        updatedAt = now;
    }

    public Long getEventId() {
        return eventId;
    }

    public boolean isMilestonesEnabled() {
        return milestonesEnabled;
    }

    public SetStatus getSetStatus() {
        return setStatus;
    }
}
