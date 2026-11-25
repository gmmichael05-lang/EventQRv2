package com.eventqr.core.scan;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "scan_purpose")
public class ScanPurpose {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long scanPurposeId;
    private Long eventId;
    private String name;
    @Enumerated(EnumType.STRING)
    private PurposeType purposeType;

    protected ScanPurpose() {
    }

    public ScanPurpose(Long eventId, String name, PurposeType purposeType) {
        this.eventId = eventId;
        this.name = name;
        this.purposeType = purposeType;
    }

    public Long getScanPurposeId() {
        return scanPurposeId;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getName() {
        return name;
    }

    public PurposeType getPurposeType() {
        return purposeType;
    }
}
