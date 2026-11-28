package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.StaffAssignmentInfo;
import com.eventqr.integration.StaffAssignmentReader;
import com.eventqr.integration.StaffAssignmentRemoved;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M04. */
@Service
class MarshalAssignmentService {
    record StaffRoleDto(Long staffAssignmentId, Long staffUserId, String fullName, String email, boolean marshal,
                        Long marshalAssignmentId) {
    }

    record MarshalDto(Long marshalAssignmentId, Long staffAssignmentId, Long eventId) {
    }

    record MarshalEventDto(Long eventId, String eventName, String venue, Instant startsAt, Instant endsAt) {
    }

    private final MarshalAssignmentRepository marshals;
    private final StaffAssignmentReader staff;
    private final EventAccessChecker access;
    private final EventReader events;
    private final Clock clock;

    MarshalAssignmentService(MarshalAssignmentRepository marshals, StaffAssignmentReader staff,
                             EventAccessChecker access, EventReader events, Clock clock) {
        this.marshals = marshals;
        this.staff = staff;
        this.access = access;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<StaffRoleDto> list(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        Map<Long, Long> active = marshals.findByEventIdAndStatus(eventId, "ACTIVE").stream()
                .collect(Collectors.toMap(MarshalAssignment::getStaffAssignmentId, MarshalAssignment::getMarshalAssignmentId));
        return staff.listActive(eventId).stream()
                .map(s -> new StaffRoleDto(s.assignmentId(), s.staffUserId(), s.fullName(), s.email(),
                        active.containsKey(s.assignmentId()), active.get(s.assignmentId())))
                .toList();
    }

    @Transactional
    MarshalDto assign(Long eventId, Long staffAssignmentId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        StaffAssignmentInfo person = staff.findActive(eventId, staffAssignmentId)
                .orElseThrow(() -> ApiException.notFound("STAFF_NOT_ASSIGNED", "Assign this user as staff first.",
                        "Open Staff Assignment and add them to the event."));
        if (marshals.findByStaffAssignmentIdAndStatus(person.assignmentId(), "ACTIVE").isPresent()) {
            throw ApiException.conflict("ALREADY_MARSHAL", person.fullName() + " is already a marshal.", "No change is needed.");
        }
        MarshalAssignment saved = marshals.save(new MarshalAssignment(person.assignmentId(), eventId, user.userId(),
                clock.instant()));
        return new MarshalDto(saved.getMarshalAssignmentId(), saved.getStaffAssignmentId(), eventId);
    }

    @Transactional
    void remove(Long eventId, Long marshalAssignmentId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        MarshalAssignment assignment = marshals.findById(marshalAssignmentId)
                .filter(m -> m.getEventId().equals(eventId) && m.isActive())
                .orElseThrow(() -> ApiException.notFound("MARSHAL_NOT_FOUND", "This marshal assignment does not exist.",
                        "Refresh the marshal list."));
        assignment.remove(clock.instant());
    }

    @Transactional(readOnly = true)
    List<MarshalEventDto> myEvents(CurrentUser user) {
        return marshals.activeEventIds(user.userId()).stream().map(events::require)
                .map(e -> new MarshalEventDto(e.eventId(), e.eventName(), e.venue(), e.startsAt(), e.endsAt()))
                .toList();
    }

    /** Losing the staff assignment ends the marshal role in the same transaction. */
    @EventListener
    void onStaffRemoved(StaffAssignmentRemoved removed) {
        marshals.findByStaffAssignmentIdAndStatus(removed.staffAssignmentId(), "ACTIVE")
                .ifPresent(m -> m.remove(clock.instant()));
    }

    EventInfo event(Long eventId) {
        return events.require(eventId);
    }
}
