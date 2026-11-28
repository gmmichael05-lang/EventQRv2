package com.eventqr.participation;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MilestoneCompletionRepository extends JpaRepository<MilestoneCompletion, Long> {
    List<MilestoneCompletion> findByRegistrationId(Long registrationId);

    boolean existsByMilestoneIdAndRegistrationId(Long milestoneId, Long registrationId);

    @Query("select count(c) from MilestoneCompletion c, Milestone m where m.milestoneId = c.milestoneId "
            + "and m.eventId = :eventId")
    long countByEventId(Long eventId);

    @Query("select c from MilestoneCompletion c, Milestone m where m.milestoneId = c.milestoneId "
            + "and m.eventId = :eventId order by c.completedAt")
    List<MilestoneCompletion> ofEvent(Long eventId);

    @Query("select coalesce(sum(m.weightPct), 0) from MilestoneCompletion c, Milestone m "
            + "where m.milestoneId = c.milestoneId and c.registrationId = :registrationId and c.counted = true")
    int countedWeight(Long registrationId);
}
