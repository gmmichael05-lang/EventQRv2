package com.eventqr.core.scan;

import com.eventqr.core.common.ApiException;
import com.eventqr.core.registration.EventRegistration;
import com.eventqr.core.registration.EventRegistrationRepository;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.ExistingQrVerificationService;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.StaffAssignmentReader;
import com.eventqr.integration.TransactionLogWriter;
import com.eventqr.integration.VisitRecorded;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ScanService {
    record ScanDto(Long registrationId, String attendeeName, String purposeName, PurposeType purposeType,
                   Instant scannedAt) {
    }

    private final EventReader events;
    private final StaffAssignmentReader staff;
    private final ScanPurposeRepository purposes;
    private final ExistingQrVerificationService qrCodes;
    private final EventRegistrationRepository registrations;
    private final EntryTransactionRepository entries;
    private final AttendanceTransactionRepository attendances;
    private final VisitTransactionRepository visits;
    private final TransactionLogWriter log;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    ScanService(EventReader events, StaffAssignmentReader staff, ScanPurposeRepository purposes,
                ExistingQrVerificationService qrCodes, EventRegistrationRepository registrations,
                EntryTransactionRepository entries, AttendanceTransactionRepository attendances,
                VisitTransactionRepository visits, TransactionLogWriter log, ApplicationEventPublisher publisher,
                Clock clock) {
        this.events = events;
        this.staff = staff;
        this.purposes = purposes;
        this.qrCodes = qrCodes;
        this.registrations = registrations;
        this.entries = entries;
        this.attendances = attendances;
        this.visits = visits;
        this.log = log;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** A rejected scan still commits its log entry (UC-15), so ApiException must not roll back. */
    @Transactional(noRollbackFor = ApiException.class)
    ScanDto scan(Long eventId, String qrValue, Long scanPurposeId, CurrentUser user) {
        EventInfo event = events.require(eventId);
        if (!staff.isActiveStaff(user.userId(), eventId)) {
            throw ApiException.forbidden("NOT_STAFF", "You are not assigned to this event.",
                    "Ask the organizer to assign you as staff.");
        }
        Instant now = clock.instant();
        if (event.hasEnded(now)) {
            throw ApiException.conflict("EVENT_ENDED", "This event has ended.", "Scanning is closed.");
        }
        ScanPurpose purpose = purposes.findById(scanPurposeId).filter(p -> p.getEventId().equals(eventId))
                .orElseThrow(() -> ApiException.notFound("PURPOSE_NOT_FOUND",
                        "This scan purpose is not part of the event.", "Choose a purpose from the list."));

        RegistrationInfo attendee;
        try {
            attendee = qrCodes.verify(qrValue, eventId);
        } catch (ApiException e) {
            log.write(eventId, null, user.userId(), "INVALID_QR", "REJECTED", purpose.getName());
            throw e;
        }
        EventRegistration registration = registrations.lock(attendee.registrationId()).orElseThrow();
        Long id = registration.getRegistrationId();

        if (alreadyRecorded(purpose, id)) {
            log.write(eventId, id, user.userId(), purpose.getPurposeType().name(), "REJECTED",
                    "Duplicate: " + purpose.getName());
            throw ApiException.conflict("DUPLICATE_SCAN",
                    attendee.attendeeName() + " already has a record for " + purpose.getName() + ".",
                    "No new scan is needed.");
        }
        switch (purpose.getPurposeType()) {
            case ENTRY -> {
                entries.save(new EntryTransaction(id, user.userId(), now));
                registration.enter();
            }
            case ATTENDANCE -> attendances.save(new AttendanceTransaction(id, user.userId(), now));
            case VISIT -> {
                VisitTransaction visit = visits.save(new VisitTransaction(id, scanPurposeId, user.userId(), now));
                publisher.publishEvent(new VisitRecorded(visit.getVisitTransactionId(), id, scanPurposeId, eventId,
                        now));
            }
        }
        log.write(eventId, id, user.userId(), purpose.getPurposeType().name(), "ACCEPTED", purpose.getName());
        return new ScanDto(id, attendee.attendeeName(), purpose.getName(), purpose.getPurposeType(), now);
    }

    private boolean alreadyRecorded(ScanPurpose purpose, Long registrationId) {
        return switch (purpose.getPurposeType()) {
            case ENTRY -> entries.existsByRegistrationId(registrationId);
            case ATTENDANCE -> attendances.existsByRegistrationId(registrationId);
            case VISIT -> visits.existsByRegistrationIdAndScanPurposeId(registrationId, purpose.getScanPurposeId());
        };
    }
}
