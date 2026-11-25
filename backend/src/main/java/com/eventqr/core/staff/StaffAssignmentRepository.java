package com.eventqr.core.staff;

import com.eventqr.integration.StaffAssignmentInfo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StaffAssignmentRepository extends JpaRepository<StaffAssignment, Long> {
    Optional<StaffAssignment> findByEventIdAndStaffUserId(Long eventId, Long staffUserId);

    boolean existsByEventIdAndStaffUserIdAndAssignmentStatus(Long eventId, Long staffUserId, String status);

    @Query("""
            select new com.eventqr.integration.StaffAssignmentInfo(s.assignmentId, s.eventId, s.staffUserId,
            u.fullName, u.email) from StaffAssignment s join UserAccount u on u.userId = s.staffUserId
            where s.eventId = :eventId and s.assignmentStatus = 'ACTIVE' order by u.fullName, s.assignmentId""")
    List<StaffAssignmentInfo> listActive(Long eventId);
}
