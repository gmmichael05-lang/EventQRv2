package com.eventqr.participation;

import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
class ProgressCalculator {
    private final MilestoneCompletionRepository completions;
    private final Clock clock;

    ProgressCalculator(MilestoneCompletionRepository completions, Clock clock) {
        this.completions = completions;
        this.clock = clock;
    }

    /** progress = min(100, sum of weights of counted completions). */
    int recompute(ParticipationStatus status) {
        completions.flush();
        int pct = Math.min(100, completions.countedWeight(status.getRegistrationId()));
        status.progress(pct, clock.instant());
        return pct;
    }
}
