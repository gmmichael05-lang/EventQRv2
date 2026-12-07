package com.eventqr.core.event;

import com.eventqr.core.common.ApiException;
import com.eventqr.core.event.EventDtos.EventDto;
import com.eventqr.core.event.EventDtos.EventRequest;
import com.eventqr.core.registration.EventRegistrationRepository;
import com.eventqr.core.scan.PurposeType;
import com.eventqr.core.scan.ScanPurpose;
import com.eventqr.core.scan.ScanPurposeRepository;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.ScheduleChangeGuard;
import com.eventqr.integration.UserRole;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService implements EventReader {
    private final EventRepository events;
    private final EventRegistrationRepository registrations;
    private final ScanPurposeRepository purposes;
    private final ObjectProvider<ScheduleChangeGuard> guards;
    private final EventRemoval removal;
    private final Clock clock;

    EventService(EventRepository events, EventRegistrationRepository registrations, ScanPurposeRepository purposes,
                 ObjectProvider<ScheduleChangeGuard> guards, EventRemoval removal, Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.purposes = purposes;
        this.guards = guards;
        this.removal = removal;
        this.clock = clock;
    }

    @Override
    public EventInfo require(Long eventId) {
        return find(eventId).info();
    }

    Event find(Long eventId) {
        return events.findById(eventId).orElseThrow(() -> ApiException.notFound("EVENT_NOT_FOUND",
                "This event does not exist.", "Refresh the event list."));
    }

    @Transactional(readOnly = true)
    List<EventDto> list(CurrentUser user) {
        Instant now = clock.instant();
        List<Event> visible = switch (user.role()) {
            case ORGANIZER -> events.findByOrganizerIdOrderByStartsAtDesc(user.userId());
            case STAFF -> events.assignedTo(user.userId());
            case ATTENDEE -> events.openOrRegistered(user.userId(), now);
        };
        Map<Long, Long> own = new HashMap<>();
        registrations.findByAttendeeId(user.userId()).forEach(r -> own.put(r.getEventId(), r.getRegistrationId()));
        return visible.stream().map(e -> EventDto.of(e, now, own.get(e.getEventId()))).toList();
    }

    @Transactional(readOnly = true)
    EventDto get(Long eventId, CurrentUser user) {
        Long own = registrations.findByEventIdAndAttendeeId(eventId, user.userId())
                .map(r -> r.getRegistrationId()).orElse(null);
        return EventDto.of(find(eventId), clock.instant(), own);
    }

    @Transactional
    EventDto create(EventRequest req, CurrentUser user) {
        user.require(UserRole.ORGANIZER);
        Instant now = clock.instant();
        Event event = new Event(user.userId(), now);
        apply(event, req);
        events.save(event);
        purposes.save(new ScanPurpose(event.getEventId(), "Entry", PurposeType.ENTRY));
        purposes.save(new ScanPurpose(event.getEventId(), "Attendance", PurposeType.ATTENDANCE));
        return EventDto.of(event, now, null);
    }

    @Transactional
    EventDto update(Long eventId, EventRequest req, CurrentUser user) {
        Event event = find(eventId);
        EventInfo info = event.info();
        if (!info.organizerId().equals(user.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only the organizer of this event can do this.",
                    "Ask the event's organizer.");
        }
        Instant now = clock.instant();
        if (info.hasStarted(now)) {
            throw ApiException.conflict("EVENT_STARTED", "The event has started, so it can no longer be edited.",
                    "Create another event if the details changed.");
        }
        apply(event, req);
        guards.forEach(g -> g.check(eventId, req.startsAt(), req.endsAt()));
        return EventDto.of(event, now, null);
    }

    @Transactional
    void delete(Long eventId, CurrentUser user) {
        EventInfo info = find(eventId).info();
        if (!info.organizerId().equals(user.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only the organizer of this event can do this.",
                    "Ask the event's organizer.");
        }
        removal.remove(eventId);
    }

    private static void apply(Event event, EventRequest req) {
        if (!req.endsAt().isAfter(req.startsAt())) {
            throw ApiException.invalidField("endsAt", "The end must be after the start.");
        }
        String description = req.description() == null || req.description().isBlank() ? null : req.description().strip();
        event.describe(req.eventName().strip(), description, req.venue().strip(), req.startsAt(), req.endsAt());
    }
}
