package com.eventqr.certificate;

import com.eventqr.core.common.ApiException;
import com.eventqr.milestone.Milestone;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class ThresholdValidator {
    record MinScore(Long milestoneId, Integer minScorePct) {
    }

    void validate(Integer threshold, List<MinScore> minScores, List<Milestone> graded) {
        if (threshold != null && (threshold < 1 || threshold > 99)) {
            throw ApiException.invalidField("participationThresholdPct", "Enter a whole number from 1 to 99.");
        }
        for (MinScore s : minScores) {
            if (s.milestoneId() == null || graded.stream().noneMatch(m -> m.getMilestoneId().equals(s.milestoneId()))) {
                throw ApiException.invalidField("minScores", "Minimum scores can be set only on graded milestones.");
            }
            if (s.minScorePct() != null && (s.minScorePct() < 0 || s.minScorePct() > 100)) {
                throw ApiException.invalidField("minScores", "Enter a percentage from 0 to 100.");
            }
        }
    }
}
