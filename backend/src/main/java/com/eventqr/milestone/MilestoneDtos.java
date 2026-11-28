package com.eventqr.milestone;

import java.time.Instant;
import java.util.List;

public final class MilestoneDtos {
    private MilestoneDtos() {
    }

    public record QuestionRequest(String questionText, List<String> choices, String correctAnswer, Integer points) {
    }

    public record MilestoneRequest(String name, String description, MilestoneType milestoneType, Integer weightPct,
                                   Instant openAt, Instant closeAt, Boolean graded, Long linkedScanPurposeId,
                                   List<QuestionRequest> questions) {
    }

    /** The organizer's view, with the answer key. */
    public record QuestionDto(Long questionId, String questionText, List<String> choices, String correctAnswer,
                              int points) {
        static QuestionDto of(QuizQuestion q) {
            return new QuestionDto(q.getQuestionId(), q.getQuestionText(), q.getChoices(), q.getCorrectAnswer(), q.getPoints());
        }
    }

    public record MilestoneDto(Long milestoneId, String name, String description, MilestoneType milestoneType,
                               int weightPct, Instant openAt, Instant closeAt, boolean graded, Integer maxScore,
                               Integer excellenceMinScorePct, Long linkedScanPurposeId, int displayOrder,
                               List<QuestionDto> questions) {
        static MilestoneDto of(Milestone m, List<QuizQuestion> questions) {
            return new MilestoneDto(m.getMilestoneId(), m.getName(), m.getDescription(), m.getMilestoneType(),
                    m.getWeightPct(), m.getOpenAt(), m.getCloseAt(), m.isGraded(), m.getMaxScore(),
                    m.getExcellenceMinScorePct(), m.getLinkedScanPurposeId(), m.getDisplayOrder(),
                    questions.stream().map(QuestionDto::of).toList());
        }
    }

    public record MilestoneSetDto(List<MilestoneDto> milestones, int totalWeight, SetStatus setStatus,
                                  boolean milestonesEnabled, boolean readOnly) {
    }

    public record SavedMilestoneDto(MilestoneDto milestone, int totalWeight, SetStatus setStatus) {
    }

    public record SettingDto(Long eventId, boolean milestonesEnabled, SetStatus setStatus, int milestoneCount,
                             int totalWeight, boolean locked, boolean eventStarted) {
    }

    public record UpdateSettingRequest(Boolean enabled) {
    }
}
