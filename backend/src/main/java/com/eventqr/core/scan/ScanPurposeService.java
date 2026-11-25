package com.eventqr.core.scan;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.ScanPurposeReader;
import com.eventqr.integration.StaffAssignmentReader;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ScanPurposeService implements ScanPurposeReader {
    record ScanPurposeDto(Long scanPurposeId, String name, PurposeType purposeType) {
        static ScanPurposeDto of(ScanPurpose p) {
            return new ScanPurposeDto(p.getScanPurposeId(), p.getName(), p.getPurposeType());
        }
    }

    private final ScanPurposeRepository purposes;
    private final EventReader events;
    private final EventAccessChecker access;
    private final StaffAssignmentReader staff;

    ScanPurposeService(ScanPurposeRepository purposes, EventReader events, EventAccessChecker access,
                       StaffAssignmentReader staff) {
        this.purposes = purposes;
        this.events = events;
        this.access = access;
        this.staff = staff;
    }

    List<ScanPurposeDto> list(Long eventId, CurrentUser user) {
        EventInfo event = events.require(eventId);
        if (!event.organizerId().equals(user.userId()) && !staff.isActiveStaff(user.userId(), eventId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not assigned to this event.",
                    "Ask the organizer to assign you as staff.");
        }
        return purposes.findByEventIdOrderByScanPurposeId(eventId).stream().map(ScanPurposeDto::of).toList();
    }

    @Transactional
    ScanPurposeDto add(Long eventId, String name, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        if (purposes.existsByEventIdAndNameIgnoreCase(eventId, name.strip())) {
            throw ApiException.conflict("PURPOSE_EXISTS", "This event already has a scan purpose with this name.",
                    "Use another name.");
        }
        return ScanPurposeDto.of(purposes.save(new ScanPurpose(eventId, name.strip(), PurposeType.VISIT)));
    }

    @Override
    public boolean isVisitPurposeOf(Long scanPurposeId, Long eventId) {
        return purposes.existsByScanPurposeIdAndEventIdAndPurposeType(scanPurposeId, eventId, PurposeType.VISIT);
    }
}
