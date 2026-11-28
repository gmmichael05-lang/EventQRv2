package com.eventqr.pause;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class PausedDurationAggregator {
    /** An open pause counts until the event end (UC-M11 3a). */
    long totalSeconds(List<PauseRecord> pauses, Instant eventEnd, Instant now) {
        Instant until = now.isBefore(eventEnd) ? now : eventEnd;
        return pauses.stream().mapToLong(p -> p.isOpen() ? PausedDurationCalculator.seconds(p.getPausedAt(), until)
                : p.durationUntil(eventEnd)).sum();
    }
}
