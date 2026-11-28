package com.eventqr.milestone;

import com.eventqr.integration.EventInfo;
import com.eventqr.participation.ParticipationState;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** First match wins: Completed, Closed, Locked, Upcoming, Open (design section 8). */
@Component
public class MilestoneStateResolver {

    public MilestoneState resolve(Milestone m, boolean completed, ParticipationState state, Instant now, EventInfo event) {
        if (completed) {
            return MilestoneState.COMPLETED;
        }
        if (!now.isBefore(m.closesAt(event.endsAt()))) {
            return MilestoneState.CLOSED;
        }
        if (state == ParticipationState.PAUSED) {
            return MilestoneState.LOCKED;
        }
        if (now.isBefore(m.opensAt(event.startsAt()))) {
            return MilestoneState.UPCOMING;
        }
        return MilestoneState.OPEN;
    }
}
