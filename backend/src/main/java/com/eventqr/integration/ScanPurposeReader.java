package com.eventqr.integration;

public interface ScanPurposeReader {
    /** True only for a booth or session (visit) purpose of this event. */
    boolean isVisitPurposeOf(Long scanPurposeId, Long eventId);
}
