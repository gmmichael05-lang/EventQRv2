package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.integration.UserRole;
import com.eventqr.participation.MilestoneCompletion;
import com.eventqr.participation.MilestoneCompletionRepository;
import com.eventqr.participation.ParticipationActivationService;
import com.eventqr.participation.ParticipationActivationService.Effective;
import com.eventqr.participation.ParticipationState;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M03. */
@Service
public class ProgressQueryService {
    public record MyMilestoneDto(Long milestoneId, String name, String description, MilestoneType milestoneType,
                                 int weightPct, Instant openAt, Instant closeAt, MilestoneState state, boolean graded,
                                 Integer maxScore, Integer score, Instant completedAt, boolean linkedToScan) {
    }

    public record MyProgressDto(Long eventId, String eventName, boolean milestonesEnabled, SetStatus setStatus,
                                ParticipationState status, int progressPct, int completedCount, int totalCount,
                                Instant pausedAt, List<MyMilestoneDto> milestones) {
    }

    public record AttendeeProgressDto(Long registrationId, String attendeeName, String attendeeEmail,
                                      ParticipationState status, int progressPct) {
    }

    private final EventReader events;
    private final EventAccessChecker access;
    private final RegistrationReader registrations;
    private final MilestoneRepository milestones;
    private final MilestoneCompletionRepository completions;
    private final ParticipationActivationService participation;
    private final MilestoneSettingsService settings;
    private final MilestoneStateResolver states;
    private final Clock clock;

    ProgressQueryService(EventReader events, EventAccessChecker access, RegistrationReader registrations,
                         MilestoneRepository milestones, MilestoneCompletionRepository completions,
                         ParticipationActivationService participation, MilestoneSettingsService settings,
                         MilestoneStateResolver states, Clock clock) {
        this.events = events;
        this.access = access;
        this.registrations = registrations;
        this.milestones = milestones;
        this.completions = completions;
        this.participation = participation;
        this.settings = settings;
        this.states = states;
        this.clock = clock;
    }

    @Transactional
    public MyProgressDto forAttendee(Long eventId, CurrentUser user) {
        user.require(UserRole.ATTENDEE);
        Long registrationId = access.requireOwnRegistration(user.userId(), eventId);
        EventInfo event = events.require(eventId);
        if (!settings.milestonesEnabled(eventId)) {
            return new MyProgressDto(eventId, event.eventName(), false, SetStatus.DRAFT, ParticipationState.NOT_STARTED,
                    0, 0, 0, null, List.of());
        }
        Effective me = participation.current(registrationId);
        List<MyMilestoneDto> list = myMilestones(registrationId, me.state(), event);
        int completed = (int) list.stream().filter(m -> m.state() == MilestoneState.COMPLETED).count();
        return new MyProgressDto(eventId, event.eventName(), true, settings.setStatus(eventId), me.state(),
                me.progressPct(), completed, list.size(), me.pausedAt(), list);
    }

    public List<MyMilestoneDto> myMilestones(Long registrationId, ParticipationState state, EventInfo event) {
        Instant now = clock.instant();
        Map<Long, MilestoneCompletion> done = completions.findByRegistrationId(registrationId).stream()
                .collect(Collectors.toMap(MilestoneCompletion::getMilestoneId, Function.identity()));
        return milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(event.eventId()).stream().map(m -> {
            MilestoneCompletion c = done.get(m.getMilestoneId());
            return new MyMilestoneDto(m.getMilestoneId(), m.getName(), m.getDescription(), m.getMilestoneType(),
                    m.getWeightPct(), m.opensAt(event.startsAt()), m.closesAt(event.endsAt()),
                    states.resolve(m, c != null, state, now, event), m.isGraded(), m.getMaxScore(),
                    c == null ? null : c.getScore(), c == null ? null : c.getCompletedAt(),
                    m.getLinkedScanPurposeId() != null);
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendeeProgressDto> forOrganizer(Long eventId, CurrentUser user, ParticipationState status, String q,
                                                  String sort) {
        access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        Map<Long, Effective> all = participation.effectiveForEvent(eventId);
        String needle = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        Comparator<AttendeeProgressDto> byName = Comparator.comparing(a -> a.attendeeName().toLowerCase(Locale.ROOT));
        Comparator<AttendeeProgressDto> order = switch (sort == null ? "progress_desc" : sort) {
            case "progress_asc" -> Comparator.comparingInt(AttendeeProgressDto::progressPct).thenComparing(byName);
            case "name" -> byName;
            default -> Comparator.comparingInt(AttendeeProgressDto::progressPct).reversed().thenComparing(byName);
        };
        return registrations.listByEvent(eventId).stream()
                .map(r -> dto(r, all.get(r.registrationId())))
                .filter(a -> status == null || a.status() == status)
                .filter(a -> needle.isEmpty() || a.attendeeName().toLowerCase(Locale.ROOT).contains(needle)
                        || a.attendeeEmail().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(order).toList();
    }

    private static AttendeeProgressDto dto(RegistrationInfo r, Effective e) {
        return new AttendeeProgressDto(r.registrationId(), r.attendeeName(), r.attendeeEmail(), e.state(), e.progressPct());
    }

    static ApiException notAttendee() {
        return ApiException.forbidden("ACCESS_DENIED", "Only attendees have milestone progress.", "Sign in as an attendee.");
    }
}
