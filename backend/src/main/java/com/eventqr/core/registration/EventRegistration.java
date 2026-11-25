package com.eventqr.core.registration;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "event_registration")
public class EventRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long registrationId;
    private Long attendeeId;
    private Long eventId;
    private String currentEventStatus = "REGISTERED";
    private Instant registeredAt;

    protected EventRegistration() {
    }

    public EventRegistration(Long attendeeId, Long eventId, Instant registeredAt) {
        this.attendeeId = attendeeId;
        this.eventId = eventId;
        this.registeredAt = registeredAt;
    }

    public void enter() {
        currentEventStatus = "ENTERED";
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public Long getAttendeeId() {
        return attendeeId;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getCurrentEventStatus() {
        return currentEventStatus;
    }
}
