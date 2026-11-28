package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.integration.UserRole;
import com.eventqr.milestone.Milestone;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.milestone.MilestoneType;
import com.eventqr.milestone.ProgressQueryService;
import com.eventqr.milestone.ProgressQueryService.MyMilestoneDto;
import com.eventqr.milestone.QuizQuestionRepository;
import com.eventqr.participation.QuizScoringService.QuizScore;
import com.eventqr.participation.SubmissionStorageService.Checked;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** UC-M05. */
@Service
public class MilestoneCompletionService {
    public record CompletionRequest(Map<String, String> answers) {
    }

    public record CompletionResultDto(Long completionId, Long milestoneId, Instant completedAt, Integer score,
                                      Integer maxScore, int progressPct) {
    }

    /** The attendee's view: questions without the answer key. */
    public record QuestionView(Long questionId, String questionText, List<String> choices, int points) {
    }

    public record MilestoneDetailDto(MyMilestoneDto milestone, List<QuestionView> questions) {
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH);

    private final MilestoneRepository milestones;
    private final QuizQuestionRepository questions;
    private final EventReader events;
    private final RegistrationReader registrations;
    private final MilestoneSettingsService settings;
    private final ParticipationActivationService participation;
    private final MilestoneCompletionRepository completions;
    private final ProgressCalculator progress;
    private final QuizScoringService scoring;
    private final SubmissionStorageService storage;
    private final LockedAttemptHandler locked;
    private final ProgressQueryService progressQuery;
    private final Clock clock;

    MilestoneCompletionService(MilestoneRepository milestones, QuizQuestionRepository questions, EventReader events,
                               RegistrationReader registrations, MilestoneSettingsService settings,
                               ParticipationActivationService participation, MilestoneCompletionRepository completions,
                               ProgressCalculator progress, QuizScoringService scoring, SubmissionStorageService storage,
                               LockedAttemptHandler locked, ProgressQueryService progressQuery, Clock clock) {
        this.milestones = milestones;
        this.questions = questions;
        this.events = events;
        this.registrations = registrations;
        this.settings = settings;
        this.participation = participation;
        this.completions = completions;
        this.progress = progress;
        this.scoring = scoring;
        this.storage = storage;
        this.locked = locked;
        this.progressQuery = progressQuery;
        this.clock = clock;
    }

    @Transactional
    public List<MyMilestoneDto> myMilestones(Long eventId, CurrentUser user) {
        return progressQuery.forAttendee(eventId, user).milestones();
    }

    /** Opening a milestone while paused is itself a locked attempt (NFR-SEC-M05). */
    @Transactional(noRollbackFor = ApiException.class)
    public MilestoneDetailDto detail(Long milestoneId, CurrentUser user) {
        Context c = context(milestoneId, user);
        ParticipationStatus status = participation.lockAndActivate(c.registrationId());
        if (status.getStatus() == ParticipationState.PAUSED) {
            throw locked.reject(c.event().eventId(), c.registrationId(), user.userId(), "Opened " + c.milestone().getName());
        }
        MyMilestoneDto view = progressQuery.myMilestones(c.registrationId(), status.getStatus(), c.event()).stream()
                .filter(m -> m.milestoneId().equals(milestoneId)).findFirst().orElseThrow();
        List<QuestionView> quiz = c.milestone().getMilestoneType() != MilestoneType.QUIZ ? List.of()
                : questions.findByMilestoneIdOrderByQuestionId(milestoneId).stream()
                .map(q -> new QuestionView(q.getQuestionId(), q.getQuestionText(), q.getChoices(), q.getPoints())).toList();
        return new MilestoneDetailDto(view, quiz);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public CompletionResultDto complete(Long milestoneId, CurrentUser user, CompletionRequest req, MultipartFile file) {
        Context c = context(milestoneId, user);
        Milestone m = c.milestone();
        ParticipationStatus status = participation.lockAndActivate(c.registrationId());
        if (status.getStatus() == ParticipationState.PAUSED) {
            throw locked.reject(c.event().eventId(), c.registrationId(), user.userId(), "Submitted " + m.getName());
        }
        if (status.getStatus() == ParticipationState.NOT_STARTED) {
            throw ApiException.conflict("CHECK_IN_FIRST", "Check in at the event first.",
                    "Show your QR code to staff at the entrance.");
        }
        Instant now = clock.instant();
        ZoneId zone = ZoneId.of("Asia/Manila");
        Instant opens = m.opensAt(c.event().startsAt());
        Instant closes = m.closesAt(c.event().endsAt());
        if (now.isBefore(opens)) {
            throw ApiException.conflict("NOT_OPEN", "This milestone opens at " + TIME.format(opens.atZone(zone)) + ".",
                    "Come back when it opens. It closes at " + TIME.format(closes.atZone(zone)) + ".");
        }
        if (!now.isBefore(closes)) {
            throw ApiException.conflict("CLOSED", "This milestone closed at " + TIME.format(closes.atZone(zone)) + ".",
                    "It can no longer be completed.");
        }
        if (completions.existsByMilestoneIdAndRegistrationId(milestoneId, c.registrationId())) {
            throw ApiException.conflict("ALREADY_COMPLETED", "You already completed this milestone.",
                    "Its weight is already in your progress.");
        }
        Integer score = null;
        String ref = null;
        switch (m.getMilestoneType()) {
            case QUIZ -> score = scoring.score(milestoneId, req == null ? null : req.answers()).score();
            case SUBMISSION -> {
                Checked checked = storage.check(file);
                ref = storage.store(checked);
            }
            case OTHER_ACTIVITY -> {
                if (m.getLinkedScanPurposeId() != null) {
                    throw ApiException.conflict("LINKED_SCAN_ONLY", "This activity is confirmed when staff scan your QR code there.",
                            "Visit the booth or session and show your QR code.");
                }
            }
        }
        MilestoneCompletion saved = completions.save(new MilestoneCompletion(milestoneId, c.registrationId(), now, score,
                ref, "IN_APP", null));
        int pct = progress.recompute(status);
        return new CompletionResultDto(saved.getCompletionId(), milestoneId, now, score, m.getMaxScore(), pct);
    }

    private Context context(Long milestoneId, CurrentUser user) {
        Milestone m = milestones.findById(milestoneId).orElseThrow(() -> ApiException.notFound("MILESTONE_NOT_FOUND",
                "This milestone does not exist.", "Refresh your milestones."));
        if (user.role() != UserRole.ATTENDEE) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only attendees complete milestones.", "Sign in as an attendee.");
        }
        RegistrationInfo registration = registrations.find(m.getEventId(), user.userId())
                .orElseThrow(() -> ApiException.forbidden("NOT_REGISTERED", "You are not registered for this event.",
                        "Register for the event first."));
        EventInfo event = events.require(m.getEventId());
        settings.requireEnabled(event.eventId());
        if (!settings.isReady(event.eventId())) {
            throw ApiException.conflict("NOT_READY", "The organizer has not finished setting up milestones.",
                    "Check again later.");
        }
        return new Context(m, event, registration.registrationId());
    }

    private record Context(Milestone milestone, EventInfo event, Long registrationId) {
    }

    /** Used by the booth-scan listener. */
    void recordLinked(Milestone m, Long registrationId, Long visitTransactionId, Instant at, ParticipationStatus status) {
        completions.save(new MilestoneCompletion(m.getMilestoneId(), registrationId, at, null, null, "LINKED_SCAN",
                visitTransactionId));
        progress.recompute(status);
    }
}
