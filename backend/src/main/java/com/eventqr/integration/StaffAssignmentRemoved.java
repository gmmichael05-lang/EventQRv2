package com.eventqr.integration;

/** Published in the transaction that removes a staff assignment. */
public record StaffAssignmentRemoved(Long staffAssignmentId, Long eventId, Long removedBy) {
}
