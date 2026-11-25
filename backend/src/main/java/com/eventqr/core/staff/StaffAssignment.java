package com.eventqr.core.staff;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "staff_assignment")
public class StaffAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long assignmentId;
    private Long eventId;
    private Long staffUserId;
    private String assignmentStatus;
    private Instant assignedAt;

    protected StaffAssignment() {
    }

    public StaffAssignment(Long eventId, Long staffUserId, Instant assignedAt) {
        this.eventId = eventId;
        this.staffUserId = staffUserId;
        activate(assignedAt);
    }

    void activate(Instant at) {
        assignmentStatus = "ACTIVE";
        assignedAt = at;
    }

    void remove() {
        assignmentStatus = "REMOVED";
    }

    boolean isActive() {
        return "ACTIVE".equals(assignmentStatus);
    }

    public Long getAssignmentId() {
        return assignmentId;
    }

    public Long getEventId() {
        return eventId;
    }
}
