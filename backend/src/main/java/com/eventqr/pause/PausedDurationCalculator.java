package com.eventqr.pause;

import java.time.Duration;
import java.time.Instant;

public final class PausedDurationCalculator {
    private PausedDurationCalculator() {
    }

    public static long seconds(Instant pausedAt, Instant resumedAt) {
        return Math.max(0, Duration.between(pausedAt, resumedAt).getSeconds());
    }
}
