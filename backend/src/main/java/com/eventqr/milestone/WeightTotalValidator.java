package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class WeightTotalValidator {
    private final MilestoneRepository milestones;
    private final MilestoneSettingsService settings;

    WeightTotalValidator(MilestoneRepository milestones, MilestoneSettingsService settings) {
        this.milestones = milestones;
        this.settings = settings;
    }

    /** Rejects a save that makes the total exceed 100% (UC-M02 11a). Returns the new total. */
    int checkTotal(Long eventId, int newWeight, Long excludeId) {
        int others = milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId).stream()
                .filter(m -> !m.getMilestoneId().equals(excludeId)).mapToInt(Milestone::getWeightPct).sum();
        int total = others + newWeight;
        if (total > 100) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "WEIGHT_OVER_100",
                    "The weights would total " + total + "%. Only " + (100 - others) + "% remains.",
                    "Lower this weight or another milestone's weight.");
        }
        return total;
    }

    SetStatus refreshSetStatus(Long eventId) {
        return settings.refreshSetStatus(eventId);
    }
}
