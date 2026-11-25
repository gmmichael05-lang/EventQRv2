package com.eventqr.core.staff;

import com.eventqr.core.common.ApiException;
import com.eventqr.core.user.UserAccount;
import com.eventqr.core.user.UserAccountRepository;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.StaffAssignmentInfo;
import com.eventqr.integration.StaffAssignmentReader;
import com.eventqr.integration.StaffAssignmentRemoved;
import com.eventqr.integration.UserRole;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class StaffService implements StaffAssignmentReader {
    private final StaffAssignmentRepository assignments;
    private final UserAccountRepository users;
    private final EventAccessChecker access;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    StaffService(StaffAssignmentRepository assignments, UserAccountRepository users, EventAccessChecker access,
                 ApplicationEventPublisher publisher, Clock clock) {
        this.assignments = assignments;
        this.users = users;
        this.access = access;
        this.publisher = publisher;
        this.clock = clock;
    }

    List<StaffAssignmentInfo> list(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        return listActive(eventId);
    }

    @Transactional
    StaffAssignmentInfo add(Long eventId, String email, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        UserAccount person = users.findByEmail(UserAccount.normalize(email))
                .filter(u -> u.getRole() == UserRole.STAFF)
                .orElseThrow(() -> ApiException.notFound("STAFF_NOT_FOUND", "No staff account uses this email.",
                        "Check the email, or ask for a staff account."));
        StaffAssignment assignment = assignments.findByEventIdAndStaffUserId(eventId, person.getUserId()).orElse(null);
        if (assignment == null) {
            assignment = new StaffAssignment(eventId, person.getUserId(), clock.instant());
        } else if (assignment.isActive()) {
            throw ApiException.conflict("ALREADY_STAFF", "This person is already staff of the event.",
                    "No change is needed.");
        } else {
            assignment.activate(clock.instant());
        }
        assignments.save(assignment);
        return new StaffAssignmentInfo(assignment.getAssignmentId(), eventId, person.getUserId(),
                person.getFullName(), person.getEmail());
    }

    @Transactional
    void remove(Long eventId, Long assignmentId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        StaffAssignment assignment = assignments.findById(assignmentId)
                .filter(a -> a.getEventId().equals(eventId) && a.isActive())
                .orElseThrow(() -> ApiException.notFound("STAFF_NOT_FOUND", "This staff assignment does not exist.",
                        "Refresh the staff list."));
        assignment.remove();
        publisher.publishEvent(new StaffAssignmentRemoved(assignmentId, eventId, user.userId()));
    }

    @Override
    public Optional<StaffAssignmentInfo> findActive(Long eventId, Long staffAssignmentId) {
        return listActive(eventId).stream().filter(s -> s.assignmentId().equals(staffAssignmentId)).findFirst();
    }

    @Override
    public List<StaffAssignmentInfo> listActive(Long eventId) {
        return assignments.listActive(eventId);
    }

    @Override
    public boolean isActiveStaff(Long userId, Long eventId) {
        return assignments.existsByEventIdAndStaffUserIdAndAssignmentStatus(eventId, userId, "ACTIVE");
    }
}
