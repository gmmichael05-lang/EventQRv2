package com.eventqr.milestone;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MilestoneRepository extends JpaRepository<Milestone, Long> {
    List<Milestone> findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(Long eventId);

    List<Milestone> findByEventIdAndLinkedScanPurposeId(Long eventId, Long scanPurposeId);

    @Query("select coalesce(sum(m.weightPct), 0) from Milestone m where m.eventId = :eventId")
    int totalWeight(Long eventId);

    @Query("select coalesce(max(m.displayOrder), -1) + 1 from Milestone m where m.eventId = :eventId")
    int nextOrder(Long eventId);
}
