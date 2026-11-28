package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.ScanPurposeReader;
import org.springframework.stereotype.Component;

@Component
class LinkedScanPurposeChecker {
    private final ScanPurposeReader purposes;

    LinkedScanPurposeChecker(ScanPurposeReader purposes) {
        this.purposes = purposes;
    }

    void check(Long eventId, Long scanPurposeId) {
        if (scanPurposeId != null && !purposes.isVisitPurposeOf(scanPurposeId, eventId)) {
            throw ApiException.invalidField("linkedScanPurposeId", "Choose a booth or session of this event.");
        }
    }
}
