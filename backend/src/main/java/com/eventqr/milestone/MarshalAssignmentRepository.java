package com.eventqr.milestone;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MarshalAssignmentRepository extends JpaRepository<MarshalAssignment, Long> {
    List<MarshalAssignment> findByEventIdAndStatus(Long eventId, String status);

    Optional<MarshalAssignment> findByStaffAssignmentIdAndStatus(Long staffAssignmentId, String status);

    @Query("""
            select m from MarshalAssignment m, StaffAssignment s where s.assignmentId = m.staffAssignmentId
            and m.eventId = :eventId and s.staffUserId = :userId and m.status = 'ACTIVE' and s.assignmentStatus = 'ACTIVE'""")
    Optional<MarshalAssignment> activeFor(Long userId, Long eventId);

    /** Serializes one marshal's resumes, so the wrong-code count stays exact. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MarshalAssignment m where m.marshalAssignmentId = :id")
    Optional<MarshalAssignment> lock(Long id);

    @Query("""
            select distinct m.eventId from MarshalAssignment m, StaffAssignment s where s.assignmentId = m.staffAssignmentId
            and s.staffUserId = :userId and m.status = 'ACTIVE' and s.assignmentStatus = 'ACTIVE'""")
    List<Long> activeEventIds(Long userId);

    @Query("""
            select count(m) > 0 from MarshalAssignment m, StaffAssignment s where s.assignmentId = m.staffAssignmentId
            and m.eventId = :eventId and s.staffUserId = :userId""")
    boolean everMarshal(Long userId, Long eventId);
}
