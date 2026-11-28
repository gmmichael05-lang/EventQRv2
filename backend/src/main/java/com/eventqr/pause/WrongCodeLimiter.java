package com.eventqr.pause;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * Five consecutive wrong codes by one marshal in one event block that marshal's resumes for five minutes (NFR-SEC-M04).
 * The count is read from the log, so a restart cannot clear it; callers hold the marshal's row lock.
 */
@Component
class WrongCodeLimiter {
    static final int LIMIT = 5;
    static final Duration BLOCK = Duration.ofMinutes(5);
    static final String BLOCKED = "Blocked";

    private final PauseActivityLogRepository logs;
    private final Clock clock;

    WrongCodeLimiter(PauseActivityLogRepository logs, Clock clock) {
        this.logs = logs;
        this.clock = clock;
    }

    /** Remaining block time, if blocked. */
    Optional<Duration> isBlocked(Long marshalId, Long eventId) {
        for (PauseActivityEntry e : recent(marshalId, eventId)) {
            if (e.getEntryType() == EntryType.RESUME) {
                return Optional.empty();
            }
            if (e.getResult() == LogResult.FLAGGED) {
                Duration left = Duration.between(clock.instant(), e.getCreatedAt().plus(BLOCK));
                return left.isNegative() || left.isZero() ? Optional.empty() : Optional.of(left);
            }
        }
        return Optional.empty();
    }

    /** The number this failure will be, counting wrong codes since the last resume or block. */
    int recordFailure(Long marshalId, Long eventId) {
        int count = 1;
        for (PauseActivityEntry e : recent(marshalId, eventId)) {
            if (e.getEntryType() == EntryType.RESUME || e.getResult() == LogResult.FLAGGED) {
                break;
            }
            if (!BLOCKED.equals(e.getDetail())) {
                count++;
            }
        }
        return count;
    }

    private List<PauseActivityEntry> recent(Long marshalId, Long eventId) {
        return logs.findByMarshalUserIdAndEventIdAndEntryTypeInOrderByLogIdDesc(marshalId, eventId,
                List.of(EntryType.WRONG_CODE, EntryType.RESUME), PageRequest.of(0, 20));
    }

    Instant now() {
        return clock.instant();
    }
}
