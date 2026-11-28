package com.eventqr.evaluation;

import com.eventqr.integration.AttendanceRecordReader;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.milestone.MarshalAssignmentRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Organizer of the event, a marshal (now or earlier), or an attendee who attended. */
@Component
class RespondentGroupResolver {
    private final MarshalAssignmentRepository marshals;
    private final RegistrationReader registrations;
    private final AttendanceRecordReader attendance;

    RespondentGroupResolver(MarshalAssignmentRepository marshals, RegistrationReader registrations,
                            AttendanceRecordReader attendance) {
        this.marshals = marshals;
        this.registrations = registrations;
        this.attendance = attendance;
    }

    Optional<UserGroup> groupOf(Long userId, EventInfo event) {
        if (event.organizerId().equals(userId)) {
            return Optional.of(UserGroup.ORGANIZER);
        }
        if (marshals.everMarshal(userId, event.eventId())) {
            return Optional.of(UserGroup.MARSHAL);
        }
        return registrations.find(event.eventId(), userId).filter(r -> attendance.hasAttended(r.registrationId()))
                .map(r -> UserGroup.ATTENDEE);
    }
}
