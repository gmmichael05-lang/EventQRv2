package com.eventqr.evaluation;

import com.eventqr.pause.EntryType;
import com.eventqr.pause.LogResult;
import com.eventqr.pause.PauseActivityEntry;
import com.eventqr.pause.PauseActivityLogRepository;
import java.util.List;
import java.util.OptionalDouble;
import org.springframework.stereotype.Component;

@Component
class MarshalTimeCalculator {
    record MarshalTimes(Long avgPauseCheckMs, Long avgResumeMs) {
    }

    private final PauseActivityLogRepository logs;

    MarshalTimeCalculator(PauseActivityLogRepository logs) {
        this.logs = logs;
    }

    MarshalTimes averages(Long eventId) {
        List<PauseActivityEntry> all = logs.findByEventIdOrderByLogIdDesc(eventId);
        return new MarshalTimes(avg(all, EntryType.PAUSE_CHECKED), avg(all, EntryType.RESUME));
    }

    private static Long avg(List<PauseActivityEntry> all, EntryType type) {
        OptionalDouble a = all.stream().filter(e -> e.getEntryType() == type && e.getResult() == LogResult.ACCEPTED
                && e.getActionDurationMs() != null).mapToLong(PauseActivityEntry::getActionDurationMs).average();
        return a.isPresent() ? Math.round(a.getAsDouble()) : null;
    }
}
