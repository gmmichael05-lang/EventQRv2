package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.EventInfo;
import com.eventqr.milestone.MilestoneDtos.MilestoneRequest;
import com.eventqr.milestone.MilestoneDtos.QuestionRequest;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Required fields, weight range and time window (UC-M02 10a, 10b). */
@Component
class MilestoneFieldValidator {

    void validate(MilestoneRequest req, EventInfo event) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.name() == null || req.name().isBlank()) {
            errors.put("name", "Enter the milestone name.");
        } else if (req.name().strip().length() > 120) {
            errors.put("name", "Use at most 120 characters.");
        }
        if (req.milestoneType() == null) {
            errors.put("milestoneType", "Choose Submission, Quiz or Other Activity.");
        }
        if (req.weightPct() == null || req.weightPct() < 1 || req.weightPct() > 100) {
            errors.put("weightPct", "Enter a whole number from 1 to 100.");
        }
        if (Boolean.TRUE.equals(req.graded()) && req.milestoneType() != MilestoneType.QUIZ) {
            errors.put("graded", "Only a quiz can be graded.");
        }
        if (req.linkedScanPurposeId() != null && req.milestoneType() != MilestoneType.OTHER_ACTIVITY) {
            errors.put("linkedScanPurposeId", "Only an Other Activity can be linked to a booth or session.");
        }
        if (req.milestoneType() == MilestoneType.QUIZ) {
            questions(req.questions(), errors);
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", errors.values().iterator().next(),
                    "Correct the marked fields and try again.", errors);
        }
        window(req.openAt(), req.closeAt(), event);
    }

    static void window(Instant open, Instant close, EventInfo event) {
        boolean bad = (open != null && close != null && !close.isAfter(open))
                || (open != null && (open.isBefore(event.startsAt()) || !open.isBefore(event.endsAt())))
                || (close != null && (!close.isAfter(event.startsAt()) || close.isAfter(event.endsAt())));
        if (bad) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WINDOW", "Invalid milestone time window.",
                    "Choose times inside the event schedule, with the close after the open.",
                    Map.of("closeAt", "Invalid milestone time window."));
        }
    }

    private static void questions(List<QuestionRequest> questions, Map<String, String> errors) {
        if (questions == null || questions.isEmpty()) {
            errors.put("questions", "Add at least one question.");
            return;
        }
        for (int i = 0; i < questions.size(); i++) {
            QuestionRequest q = questions.get(i);
            String where = "Question " + (i + 1) + ": ";
            List<String> choices = q.choices() == null ? List.of() : q.choices();
            if (q.questionText() == null || q.questionText().isBlank()) {
                errors.put("questions", where + "enter the question.");
            } else if (choices.size() < 2 || choices.size() > 6) {
                errors.put("questions", where + "give 2 to 6 choices.");
            } else if (choices.stream().anyMatch(c -> c == null || c.isBlank() || c.length() > 300)) {
                errors.put("questions", where + "fill in every choice, up to 300 characters.");
            } else if (new HashSet<>(choices.stream().map(String::strip).toList()).size() != choices.size()) {
                errors.put("questions", where + "each choice must be different.");
            } else if (q.correctAnswer() == null || !choices.stream().map(String::strip).toList()
                    .contains(q.correctAnswer().strip())) {
                errors.put("questions", where + "select the correct choice.");
            } else if (q.points() != null && (q.points() < 1 || q.points() > 100)) {
                errors.put("questions", where + "points must be from 1 to 100.");
            }
            if (errors.containsKey("questions")) {
                return;
            }
        }
    }
}
