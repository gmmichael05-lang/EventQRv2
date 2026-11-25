package com.eventqr.core.scan;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanPurposeRepository extends JpaRepository<ScanPurpose, Long> {
    List<ScanPurpose> findByEventIdOrderByScanPurposeId(Long eventId);

    boolean existsByEventIdAndNameIgnoreCase(Long eventId, String name);

    boolean existsByScanPurposeIdAndEventIdAndPurposeType(Long id, Long eventId, PurposeType type);
}
