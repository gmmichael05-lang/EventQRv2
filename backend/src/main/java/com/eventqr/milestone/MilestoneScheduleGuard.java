package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.ScheduleChangeGuard;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Refuses an event schedule that would leave a milestone window outside it. */
@Component
class MilestoneScheduleGuard implements ScheduleChangeGuard {
    private final MilestoneRepository milestones;

    MilestoneScheduleGuard(MilestoneRepository milestones) {
        this.milestones = milestones;
    }

    @Override
    public void check(Long eventId, Instant startsAt, Instant endsAt) {
        boolean outside = milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId).stream().anyMatch(m ->
                (m.getOpenAt() != null && (m.getOpenAt().isBefore(startsAt) || !m.getOpenAt().isBefore(endsAt)))
                        || (m.getCloseAt() != null && (!m.getCloseAt().isAfter(startsAt) || m.getCloseAt().isAfter(endsAt))));
        if (outside) {
            throw ApiException.conflict("SCHEDULE_CONFLICT", "A milestone time window would fall outside the new schedule.",
                    "Change the milestone windows first, or keep the schedule.");
        }
    }
}
