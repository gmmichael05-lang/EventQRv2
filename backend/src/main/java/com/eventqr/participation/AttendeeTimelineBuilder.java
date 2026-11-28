package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.AttendanceRecordReader;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.core.user.UserAccount;
import com.eventqr.core.user.UserAccountRepository;
import com.eventqr.milestone.Milestone;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.pause.EntryType;
import com.eventqr.pause.PauseActivityEntry;
import com.eventqr.pause.PauseActivityLogRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Merges entry, completions and the pause log into one ordered list (SDD 2.2). */
@Component
public class AttendeeTimelineBuilder {
    public record TimelineItemDto(Instant at, String kind, String title, String detail) {
    }

    public record TimelineDto(Long registrationId, String attendeeName, ParticipationState status, int progressPct,
                              List<TimelineItemDto> items) {
    }

    private final RegistrationReader registrations;
    private final EventAccessChecker access;
    private final AttendanceRecordReader attendance;
    private final MilestoneCompletionRepository completions;
    private final MilestoneRepository milestones;
    private final PauseActivityLogRepository logs;
    private final UserAccountRepository users;
    private final ParticipationActivationService participation;

    AttendeeTimelineBuilder(RegistrationReader registrations, EventAccessChecker access, AttendanceRecordReader attendance,
                            MilestoneCompletionRepository completions, MilestoneRepository milestones,
                            PauseActivityLogRepository logs, UserAccountRepository users,
                            ParticipationActivationService participation) {
        this.registrations = registrations;
        this.access = access;
        this.attendance = attendance;
        this.completions = completions;
        this.milestones = milestones;
        this.logs = logs;
        this.users = users;
        this.participation = participation;
    }

    @Transactional(readOnly = true)
    public List<TimelineItemDto> build(Long registrationId, CurrentUser user) {
        RegistrationInfo r = registrations.require(registrationId);
        access.requireOrganizer(user.userId(), r.eventId());
        return items(r);
    }

    public List<TimelineItemDto> items(RegistrationInfo r) {
        List<TimelineItemDto> items = new ArrayList<>();
        attendance.firstAttendedAt(r.registrationId())
                .ifPresent(at -> items.add(new TimelineItemDto(at, "ENTRY", "Checked in", null)));
        Map<Long, Milestone> byId = milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(r.eventId()).stream()
                .collect(Collectors.toMap(Milestone::getMilestoneId, Function.identity()));
        for (MilestoneCompletion c : completions.findByRegistrationId(r.registrationId())) {
            Milestone m = byId.get(c.getMilestoneId());
            String detail = "+" + m.getWeightPct() + "%" + (c.getScore() != null ? ", score " + c.getScore() + " of "
                    + m.getMaxScore() : "") + ("LINKED_SCAN".equals(c.getSource()) ? ", by booth scan" : "");
            items.add(new TimelineItemDto(c.getCompletedAt(), "COMPLETION", m.getName(), detail));
        }
        List<PauseActivityEntry> log = logs.findByRegistrationIdOrderByLogId(r.registrationId());
        Map<Long, String> names = users.findAllById(log.stream().map(PauseActivityEntry::getActorUserId).distinct().toList())
                .stream().collect(Collectors.toMap(UserAccount::getUserId, UserAccount::getFullName));
        Map<Long, Instant> pausedAt = log.stream()
                .filter(x -> x.getEntryType() == EntryType.PAUSE && x.getPauseId() != null)
                .collect(Collectors.toMap(PauseActivityEntry::getPauseId, PauseActivityEntry::getCreatedAt, (a, b) -> a));
        for (PauseActivityEntry e : log) {
            String who = names.get(e.getActorUserId());
            String took = e.getActionDurationMs() == null ? "" : ", took " + Math.round(e.getActionDurationMs() / 1000.0) + " s";
            TimelineItemDto item = switch (e.getEntryType()) {
                case PAUSE -> new TimelineItemDto(e.getCreatedAt(), "PAUSE", "Paused", "Requested by attendee");
                case PAUSE_CHECKED -> new TimelineItemDto(e.getCreatedAt(), "CHECK", "Pause checked", "Marshal " + who + took);
                case RESUME -> new TimelineItemDto(e.getCreatedAt(), "RESUME", "Resumed",
                        "Marshal " + who + pausedFor(pausedAt.get(e.getPauseId()), e.getCreatedAt()) + took);
                case WRONG_CODE -> new TimelineItemDto(e.getCreatedAt(), "WRONG_CODE", "Wrong code", "Marshal " + who);
                case LOCKED_ATTEMPT -> new TimelineItemDto(e.getCreatedAt(), "FLAG", "Locked milestone attempt", e.getDetail());
                case UNAUTHORIZED_RESUME -> new TimelineItemDto(e.getCreatedAt(), "FLAG", "Resume refused", e.getDetail());
                case EXIT_WITHOUT_PAUSE -> new TimelineItemDto(e.getCreatedAt(), "EXIT_WITHOUT_PAUSE",
                        "Left without pausing", "Marshal " + who);
                case CODE_CHANGED -> null;
            };
            if (item != null) {
                items.add(item);
            }
        }
        items.sort(Comparator.comparing(TimelineItemDto::at));
        return items;
    }

    static ApiException notFound() {
        return ApiException.notFound("REGISTRATION_NOT_FOUND", "This attendee does not exist.", "Refresh the list.");
    }

    /** ", paused 24 min" from the matching pause entry; empty when that entry is missing. */
    static String pausedFor(Instant pausedAt, Instant resumedAt) {
        if (pausedAt == null) {
            return "";
        }
        long sec = Math.max(0, Duration.between(pausedAt, resumedAt).getSeconds());
        String span = sec < 60 ? sec + " s"
                : sec < 3600 ? sec / 60 + " min"
                : sec / 3600 + " h " + (sec % 3600) / 60 + " min";
        return ", paused " + span;
    }
}
