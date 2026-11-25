package com.eventqr.integration;

public record StaffAssignmentInfo(Long assignmentId, Long eventId, Long staffUserId, String fullName, String email) {
}
