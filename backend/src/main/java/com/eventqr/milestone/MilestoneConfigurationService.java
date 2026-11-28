package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.milestone.MilestoneDtos.MilestoneDto;
import com.eventqr.milestone.MilestoneDtos.MilestoneRequest;
import com.eventqr.milestone.MilestoneDtos.MilestoneSetDto;
import com.eventqr.milestone.MilestoneDtos.SavedMilestoneDto;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M02. */
@Service
class MilestoneConfigurationService {
    private final MilestoneRepository milestones;
    private final QuizQuestionRepository questionRows;
    private final QuizQuestionService questions;
    private final MilestoneFieldValidator fields;
    private final WeightTotalValidator weights;
    private final LinkedScanPurposeChecker linked;
    private final MilestoneSettingsService settings;
    private final EventAccessChecker access;
    private final Clock clock;

    MilestoneConfigurationService(MilestoneRepository milestones, QuizQuestionRepository questionRows,
                                  QuizQuestionService questions, MilestoneFieldValidator fields,
                                  WeightTotalValidator weights, LinkedScanPurposeChecker linked,
                                  MilestoneSettingsService settings, EventAccessChecker access, Clock clock) {
        this.milestones = milestones;
        this.questionRows = questionRows;
        this.questions = questions;
        this.fields = fields;
        this.weights = weights;
        this.linked = linked;
        this.settings = settings;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    MilestoneSetDto list(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        List<Milestone> all = milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId);
        Map<Long, List<QuizQuestion>> byMilestone = questionsOf(all);
        return new MilestoneSetDto(
                all.stream().map(m -> MilestoneDto.of(m, byMilestone.getOrDefault(m.getMilestoneId(), List.of()))).toList(),
                all.stream().mapToInt(Milestone::getWeightPct).sum(), settings.setStatus(eventId),
                settings.milestonesEnabled(eventId), event.hasStarted(clock.instant()));
    }

    @Transactional
    SavedMilestoneDto create(Long eventId, MilestoneRequest req, CurrentUser user) {
        EventInfo event = editable(eventId, user);
        fields.validate(req, event);
        linked.check(eventId, req.linkedScanPurposeId());
        int total = weights.checkTotal(eventId, req.weightPct(), null);
        Milestone milestone = new Milestone(eventId, milestones.nextOrder(eventId));
        return save(milestone, req, total);
    }

    @Transactional
    SavedMilestoneDto update(Long eventId, Long milestoneId, MilestoneRequest req, CurrentUser user) {
        EventInfo event = editable(eventId, user);
        Milestone milestone = find(eventId, milestoneId);
        fields.validate(req, event);
        linked.check(eventId, req.linkedScanPurposeId());
        int total = weights.checkTotal(eventId, req.weightPct(), milestoneId);
        return save(milestone, req, total);
    }

    @Transactional
    void delete(Long eventId, Long milestoneId, CurrentUser user) {
        editable(eventId, user);
        Milestone milestone = find(eventId, milestoneId);
        questionRows.deleteByMilestoneId(milestoneId);
        milestones.delete(milestone);
        milestones.flush();
        weights.refreshSetStatus(eventId);
    }

    private SavedMilestoneDto save(Milestone milestone, MilestoneRequest req, int total) {
        boolean quiz = req.milestoneType() == MilestoneType.QUIZ;
        String description = req.description() == null || req.description().isBlank() ? null : req.description().strip();
        milestone.describe(req.name().strip(), description, req.milestoneType(), req.weightPct(), req.openAt(),
                req.closeAt(), quiz && Boolean.TRUE.equals(req.graded()), req.linkedScanPurposeId());
        milestones.saveAndFlush(milestone);
        int max = questions.saveQuestions(milestone.getMilestoneId(), quiz ? req.questions() : List.of());
        milestone.maxScore(quiz ? max : null);
        milestones.flush();
        SetStatus status = weights.refreshSetStatus(milestone.getEventId());
        return new SavedMilestoneDto(MilestoneDto.of(milestone,
                questionRows.findByMilestoneIdOrderByQuestionId(milestone.getMilestoneId())), total, status);
    }

    private EventInfo editable(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        if (event.hasStarted(clock.instant())) {
            throw ApiException.conflict("EVENT_STARTED", "The event has started, so milestones are read-only.",
                    "Milestones can be changed only before the event starts.");
        }
        if (!settings.milestonesEnabled(eventId)) {
            throw ApiException.conflict("MILESTONES_DISABLED", "Milestones are turned off for this event.",
                    "Turn milestones on in Milestone Settings first.");
        }
        return event;
    }

    private Milestone find(Long eventId, Long milestoneId) {
        return milestones.findById(milestoneId).filter(m -> m.getEventId().equals(eventId))
                .orElseThrow(() -> ApiException.notFound("MILESTONE_NOT_FOUND", "This milestone does not exist.",
                        "Refresh the milestone list."));
    }

    private Map<Long, List<QuizQuestion>> questionsOf(List<Milestone> all) {
        List<Long> ids = all.stream().map(Milestone::getMilestoneId).toList();
        return ids.isEmpty() ? Map.of() : questionRows.findByMilestoneIdInOrderByQuestionId(ids).stream()
                .collect(Collectors.groupingBy(QuizQuestion::getMilestoneId));
    }
}
