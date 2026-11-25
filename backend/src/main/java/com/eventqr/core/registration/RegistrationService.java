package com.eventqr.core.registration;

import com.eventqr.core.common.ApiException;
import com.eventqr.core.event.Event;
import com.eventqr.core.event.EventDtos.EventDto;
import com.eventqr.core.event.EventRepository;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.integration.UserRole;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    /** No 0/O or 1/I, so it can be read aloud. */
    private static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    record RegistrationDto(Long registrationId, String currentEventStatus, EventDto event) {
    }

    record QrDto(Long registrationId, Long eventId, String eventName, String attendeeName, String email,
                 String credentialId, String qrValue) {
    }

    private final EventRegistrationRepository registrations;
    private final QrCredentialRepository credentials;
    private final EventRepository eventRows;
    private final EventReader events;
    private final EventAccessChecker access;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    RegistrationService(EventRegistrationRepository registrations, QrCredentialRepository credentials,
                        EventRepository eventRows, EventReader events, EventAccessChecker access, Clock clock) {
        this.registrations = registrations;
        this.credentials = credentials;
        this.eventRows = eventRows;
        this.events = events;
        this.access = access;
        this.clock = clock;
    }

    @Transactional
    RegistrationDto register(Long eventId, CurrentUser user) {
        user.require(UserRole.ATTENDEE);
        EventInfo event = events.require(eventId);
        Instant now = clock.instant();
        if (event.hasEnded(now)) {
            throw ApiException.conflict("EVENT_ENDED", "This event has ended.", "Choose another event.");
        }
        if (registrations.existsByEventIdAndAttendeeId(eventId, user.userId())) {
            throw ApiException.conflict("ALREADY_REGISTERED", "You are already registered for this event.",
                    "Open the event to see your QR code.");
        }
        return dto(create(user.userId(), eventId, now), now);
    }

    @Transactional
    public EventRegistration create(Long attendeeId, Long eventId, Instant now) {
        EventRegistration registration = registrations.save(new EventRegistration(attendeeId, eventId, now));
        byte[] secret = new byte[24];
        random.nextBytes(secret);
        String qr = "EQR." + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        String code = random.ints(8, 0, CODE_LETTERS.length())
                .mapToObj(i -> String.valueOf(CODE_LETTERS.charAt(i))).collect(Collectors.joining("", "QR-", ""));
        credentials.save(new QrCredential(registration.getRegistrationId(), qr, code, now));
        return registration;
    }

    @Transactional(readOnly = true)
    List<RegistrationDto> mine(CurrentUser user) {
        Instant now = clock.instant();
        List<EventRegistration> own = registrations.findByAttendeeId(user.userId());
        Map<Long, Event> byId = eventRows.findAllById(own.stream().map(EventRegistration::getEventId).toList())
                .stream().collect(Collectors.toMap(Event::getEventId, Function.identity()));
        return own.stream()
                .map(r -> new RegistrationDto(r.getRegistrationId(), r.getCurrentEventStatus(),
                        EventDto.of(byId.get(r.getEventId()), now, r.getRegistrationId())))
                .sorted(Comparator.comparing((RegistrationDto r) -> r.event().startsAt()).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    QrDto qr(Long registrationId, CurrentUser user) {
        EventRegistration registration = requireOwn(registrationId, user);
        QrCredential credential = credentials.findByRegistrationId(registrationId).orElseThrow();
        EventInfo event = events.require(registration.getEventId());
        return new QrDto(registrationId, event.eventId(), event.eventName(), user.fullName(), user.email(),
                credential.getCredentialCode(), credential.getQrValue());
    }

    List<RegistrationInfo> listForOrganizer(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        return registrations.listByEvent(eventId);
    }

    public EventRegistration requireOwn(Long registrationId, CurrentUser user) {
        EventRegistration registration = registrations.findById(registrationId)
                .orElseThrow(RegistrationService::missing);
        if (!registration.getAttendeeId().equals(user.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "This registration belongs to someone else.",
                    "Open your own registration.");
        }
        return registration;
    }

    private RegistrationDto dto(EventRegistration r, Instant now) {
        Event event = eventRows.findById(r.getEventId()).orElseThrow();
        return new RegistrationDto(r.getRegistrationId(), r.getCurrentEventStatus(),
                EventDto.of(event, now, r.getRegistrationId()));
    }

    static ApiException missing() {
        return ApiException.notFound("REGISTRATION_NOT_FOUND", "This registration does not exist.",
                "Refresh the list.");
    }
}
