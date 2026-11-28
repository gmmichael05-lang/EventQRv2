package com.eventqr.evaluation;

import com.eventqr.participation.MilestoneCompletion;
import com.eventqr.participation.MilestoneCompletionRepository;
import com.eventqr.pause.EntryType;
import com.eventqr.pause.LogResult;
import com.eventqr.pause.PauseActivityEntry;
import com.eventqr.pause.PauseActivityLogRepository;
import com.eventqr.pause.PauseRecord;
import com.eventqr.pause.PauseRecordRepository;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Share of relay attempts by test accounts that were rejected or flagged. A completion accepted while a test account
 * was paused counts as an attempt that got through (design section 13); otherwise the measure could only be 100%.
 */
@Component
class RelayPreventionCalculator {
    private static final Set<EntryType> ATTEMPTS = EnumSet.of(EntryType.LOCKED_ATTEMPT, EntryType.WRONG_CODE,
            EntryType.UNAUTHORIZED_RESUME);

    private final RelayTestAccountRepository testAccounts;
    private final PauseActivityLogRepository logs;
    private final PauseRecordRepository pauses;
    private final MilestoneCompletionRepository completions;

    RelayPreventionCalculator(RelayTestAccountRepository testAccounts, PauseActivityLogRepository logs,
                              PauseRecordRepository pauses, MilestoneCompletionRepository completions) {
        this.testAccounts = testAccounts;
        this.logs = logs;
        this.pauses = pauses;
        this.completions = completions;
    }

    Ratio rate(Long eventId) {
        Set<Long> accounts = testAccounts.findByEventId(eventId).stream().map(RelayTestAccount::getRegistrationId)
                .collect(Collectors.toSet());
        if (accounts.isEmpty()) {
            return Ratio.of(0, 0, 95);
        }
        List<PauseActivityEntry> attempts = logs.findByEventIdAndRegistrationIdInOrderByLogId(eventId, accounts).stream()
                .filter(e -> ATTEMPTS.contains(e.getEntryType()) && !"Blocked".equals(e.getDetail())).toList();
        int stopped = (int) attempts.stream().filter(e -> e.getResult() != LogResult.ACCEPTED).count();
        List<PauseRecord> windows = pauses.ofEvent(eventId).stream().filter(p -> accounts.contains(p.getRegistrationId()))
                .toList();
        int through = (int) completions.ofEvent(eventId).stream().filter(c -> accounts.contains(c.getRegistrationId()))
                .filter(c -> windows.stream().anyMatch(p -> p.getRegistrationId().equals(c.getRegistrationId())
                        && inside(c, p))).count();
        return Ratio.of(stopped, attempts.size() + through, 95);
    }

    private static boolean inside(MilestoneCompletion c, PauseRecord p) {
        Instant at = c.getCompletedAt();
        return !at.isBefore(p.getPausedAt()) && (p.getResumedAt() == null || at.isBefore(p.getResumedAt()));
    }
}
