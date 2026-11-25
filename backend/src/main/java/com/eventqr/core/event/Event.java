package com.eventqr.core.event;

import com.eventqr.integration.EventInfo;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "event")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long eventId;
    private Long organizerId;
    private String eventName;
    private String description;
    private String venue;
    private Instant startsAt;
    private Instant endsAt;
    private String status = "APPROVED";
    private Instant createdAt;

    protected Event() {
    }

    public Event(Long organizerId, Instant createdAt) {
        this.organizerId = organizerId;
        this.createdAt = createdAt;
    }

    public void describe(String eventName, String description, String venue, Instant startsAt, Instant endsAt) {
        this.eventName = eventName;
        this.description = description;
        this.venue = venue;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    public EventInfo info() {
        return new EventInfo(eventId, eventName, venue, organizerId, startsAt, endsAt);
    }

    public Long getEventId() {
        return eventId;
    }

    public String getDescription() {
        return description;
    }
}
