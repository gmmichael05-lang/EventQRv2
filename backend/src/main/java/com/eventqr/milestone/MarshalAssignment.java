package com.eventqr.milestone;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "marshal_assignment")
public class MarshalAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long marshalAssignmentId;
    private Long staffAssignmentId;
    private Long eventId;
    private String status;
    private Long assignedBy;
    private Instant assignedAt;
    private Instant removedAt;

    protected MarshalAssignment() {
    }

    MarshalAssignment(Long staffAssignmentId, Long eventId, Long assignedBy, Instant now) {
        this.staffAssignmentId = staffAssignmentId;
        this.eventId = eventId;
        this.assignedBy = assignedBy;
        this.assignedAt = now;
        this.status = "ACTIVE";
    }

    void remove(Instant now) {
        status = "REMOVED";
        removedAt = now;
    }

    public Long getMarshalAssignmentId() {
        return marshalAssignmentId;
    }

    public Long getStaffAssignmentId() {
        return staffAssignmentId;
    }

    public Long getEventId() {
        return eventId;
    }

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }
}
