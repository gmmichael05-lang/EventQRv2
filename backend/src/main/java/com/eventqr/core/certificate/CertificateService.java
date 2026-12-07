package com.eventqr.core.certificate;

import com.eventqr.core.common.ApiException;
import com.eventqr.core.registration.EventRegistration;
import com.eventqr.core.registration.EventRegistrationRepository;
import com.eventqr.core.registration.RegistrationService;
import com.eventqr.integration.AttendanceRecordReader;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.ExistingCertificateGeneration;
import com.eventqr.integration.MilestoneModeReader;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CertificateService implements ExistingCertificateGeneration {
    record CertificateDto(String certificateNo, String certificateType, String eventName, String venue,
                          Instant eventDate, String attendeeName, Instant issuedAt) {
    }

    private static final List<String> RANK = List.of("EXCELLENCE", "COMPLETION", "PARTICIPATION", "ATTENDANCE");

    private final CertificateRepository certificates;
    private final EventRegistrationRepository registrations;
    private final RegistrationService registrationService;
    private final EventReader events;
    private final AttendanceRecordReader attendance;
    private final ObjectProvider<MilestoneModeReader> milestoneMode;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    CertificateService(CertificateRepository certificates, EventRegistrationRepository registrations,
                       RegistrationService registrationService, EventReader events,
                       AttendanceRecordReader attendance, ObjectProvider<MilestoneModeReader> milestoneMode,
                       Clock clock) {
        this.certificates = certificates;
        this.registrations = registrations;
        this.registrationService = registrationService;
        this.events = events;
        this.attendance = attendance;
        this.milestoneMode = milestoneMode;
        this.clock = clock;
    }

    /** The highest certificate the attendee holds. */
    @Transactional
    CertificateDto get(Long registrationId, CurrentUser user) {
        return list(registrationId, user).get(0);
    }

    /** Every certificate the attendee holds for the event, highest first. */
    @Transactional
    List<CertificateDto> list(Long registrationId, CurrentUser user) {
        EventRegistration registration = registrationService.requireOwn(registrationId, user);
        EventInfo event = events.require(registration.getEventId());
        List<Certificate> held = certificates.findByRegistrationIdOrderByIssuedAtAscCertificateIdAsc(registrationId);
        if (held.isEmpty()) {
            held = List.of(issueAttendance(registration, event));
        }
        return held.stream()
                .sorted(Comparator.comparingInt(c -> RANK.indexOf(c.getCertificateType())))
                .map(c -> new CertificateDto(c.getCertificateNo(), c.getCertificateType(), event.eventName(),
                        event.venue(), event.startsAt(), user.fullName(), c.getIssuedAt()))
                .toList();
    }

    private Certificate issueAttendance(EventRegistration registration, EventInfo event) {
        if (!event.hasEnded(clock.instant())) {
            throw ApiException.conflict("NOT_AVAILABLE_YET", "The certificate is available after the event ends.",
                    "Come back after the event.");
        }
        MilestoneModeReader mode = milestoneMode.getIfAvailable(() -> eventId -> false);
        if (mode.milestonesEnabled(event.eventId())) {
            throw ApiException.conflict("NOT_FINALIZED", "The organizer has not finalized the certificates yet.",
                    "Check again later.");
        }
        if (!attendance.hasAttended(registration.getRegistrationId())) {
            throw ApiException.conflict("NOT_ATTENDED", "There is no attendance record for you at this event.",
                    "Contact the organizer if you attended.");
        }
        return issue(registration.getRegistrationId(), "ATTENDANCE");
    }

    @Override
    @Transactional
    public void generate(Long attendeeId, Long eventId, String certificateType) {
        EventRegistration registration = registrations.findByEventIdAndAttendeeId(eventId, attendeeId)
                .orElseThrow(() -> ApiException.notFound("REGISTRATION_NOT_FOUND",
                        "The attendee is not registered for this event.", "Check the attendee."));
        issue(registration.getRegistrationId(), certificateType);
    }

    private Certificate issue(Long registrationId, String type) {
        registrations.lock(registrationId);
        return certificates.findByRegistrationIdAndCertificateType(registrationId, type).orElseGet(() -> {
            byte[] bytes = new byte[5];
            random.nextBytes(bytes);
            Instant now = clock.instant();
            String number = "EQR-" + Year.from(now.atZone(ZoneOffset.UTC)) + "-"
                    + HexFormat.of().formatHex(bytes).toUpperCase(Locale.ROOT);
            return certificates.save(new Certificate(registrationId, number, type, now));
        });
    }
}
