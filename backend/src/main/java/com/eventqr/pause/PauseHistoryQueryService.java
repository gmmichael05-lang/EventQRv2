package com.eventqr.pause;

import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.core.user.UserAccount;
import com.eventqr.core.user.UserAccountRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M11. */
@Service
public class PauseHistoryQueryService {
    public record LogEntryDto(Long logId, EntryType entryType, LogResult result, Long registrationId, String attendeeName,
                              Long marshalUserId, String marshalName, String actorName, String detail,
                              Long actionDurationMs, Instant createdAt) {
    }

    public record AttendeeTotalDto(Long registrationId, String attendeeName, long totalPausedSec, int pauses,
                                   long flaggedAttempts, boolean notResumed) {
    }

    public record Person(Long id, String name) {
    }

    public record PauseHistoryDto(List<LogEntryDto> entries, int total, int page, int size, List<AttendeeTotalDto> totals,
                                  List<Person> marshals, List<Person> attendees) {
    }

    private final PauseActivityLogRepository logs;
    private final PauseRecordRepository pauses;
    private final RegistrationReader registrations;
    private final UserAccountRepository users;
    private final EventAccessChecker access;
    private final PausedDurationAggregator aggregator;
    private final Clock clock;

    PauseHistoryQueryService(PauseActivityLogRepository logs, PauseRecordRepository pauses,
                             RegistrationReader registrations, UserAccountRepository users, EventAccessChecker access,
                             PausedDurationAggregator aggregator, Clock clock) {
        this.logs = logs;
        this.pauses = pauses;
        this.registrations = registrations;
        this.users = users;
        this.access = access;
        this.aggregator = aggregator;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PauseHistoryDto query(Long eventId, CurrentUser user, EntryType type, LogResult result, Long marshalUserId,
                                 Long registrationId, int page, int size) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        List<PauseActivityEntry> all = logs.findByEventIdOrderByLogIdDesc(eventId);
        Map<Long, String> attendeeNames = registrations.listByEvent(eventId).stream()
                .collect(Collectors.toMap(RegistrationInfo::registrationId, RegistrationInfo::attendeeName));
        Map<Long, String> userNames = names(all);
        List<PauseActivityEntry> filtered = all.stream()
                .filter(e -> type == null || e.getEntryType() == type)
                .filter(e -> result == null || e.getResult() == result)
                .filter(e -> marshalUserId == null || marshalUserId.equals(e.getMarshalUserId()))
                .filter(e -> registrationId == null || registrationId.equals(e.getRegistrationId()))
                .toList();
        int safeSize = Math.max(1, Math.min(size, 200));
        int from = Math.min(filtered.size(), Math.max(0, page) * safeSize);
        List<LogEntryDto> entries = filtered.subList(from, Math.min(filtered.size(), from + safeSize)).stream()
                .map(e -> new LogEntryDto(e.getLogId(), e.getEntryType(), e.getResult(), e.getRegistrationId(),
                        attendeeNames.get(e.getRegistrationId()), e.getMarshalUserId(), userNames.get(e.getMarshalUserId()),
                        userNames.get(e.getActorUserId()), e.getDetail(), e.getActionDurationMs(), e.getCreatedAt()))
                .toList();
        return new PauseHistoryDto(entries, filtered.size(), page, safeSize, totals(eventId, event, all, attendeeNames),
                all.stream().map(PauseActivityEntry::getMarshalUserId).filter(Objects::nonNull).distinct()
                        .map(id -> new Person(id, userNames.get(id))).toList(),
                all.stream().map(PauseActivityEntry::getRegistrationId).filter(Objects::nonNull).distinct()
                        .map(id -> new Person(id, attendeeNames.get(id))).toList());
    }

    public List<AttendeeTotalDto> totals(Long eventId, EventInfo event, List<PauseActivityEntry> all,
                                         Map<Long, String> attendeeNames) {
        Instant now = clock.instant();
        Map<Long, List<PauseRecord>> byAttendee = pauses.ofEvent(eventId).stream()
                .collect(Collectors.groupingBy(PauseRecord::getRegistrationId));
        Map<Long, Long> flags = new HashMap<>();
        all.stream().filter(e -> e.getResult() == LogResult.FLAGGED && e.getRegistrationId() != null)
                .forEach(e -> flags.merge(e.getRegistrationId(), 1L, Long::sum));
        return attendeeNames.keySet().stream()
                .filter(id -> byAttendee.containsKey(id) || flags.containsKey(id))
                .map(id -> {
                    List<PauseRecord> mine = byAttendee.getOrDefault(id, List.of());
                    boolean notResumed = event.hasEnded(now) && mine.stream().anyMatch(p -> p.isOpen()
                            || "NOT_RESUMED".equals(p.getStatus()));
                    return new AttendeeTotalDto(id, attendeeNames.get(id), aggregator.totalSeconds(mine, event.endsAt(), now),
                            mine.size(), flags.getOrDefault(id, 0L), notResumed);
                })
                .sorted(Comparator.comparing(AttendeeTotalDto::attendeeName))
                .toList();
    }

    private Map<Long, String> names(List<PauseActivityEntry> all) {
        List<Long> ids = all.stream().flatMap(e -> java.util.stream.Stream.of(e.getActorUserId(), e.getMarshalUserId()))
                .filter(Objects::nonNull).distinct().toList();
        return users.findAllById(ids).stream().collect(Collectors.toMap(UserAccount::getUserId, UserAccount::getFullName));
    }
}
