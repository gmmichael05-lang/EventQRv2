package com.eventqr.participation;

import java.util.Map;

public record DashboardSummary(int attendees, int active, int paused, int notStarted, double averageProgressPct,
                               long flaggedAttempts, Long avgPauseCheckMs, Long avgResumeMs,
                               Map<String, Long> countByType) {
}
