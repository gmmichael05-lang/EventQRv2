package com.eventqr.integration;

import java.util.List;
import java.util.Optional;

/** Reads existing staff assignments (UC-21). Named in SDD 1.4. */
public interface StaffAssignmentReader {
    Optional<StaffAssignmentInfo> findActive(Long eventId, Long staffAssignmentId);

    List<StaffAssignmentInfo> listActive(Long eventId);

    boolean isActiveStaff(Long userId, Long eventId);
}
