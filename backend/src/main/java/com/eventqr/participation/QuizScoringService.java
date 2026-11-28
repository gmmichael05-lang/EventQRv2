package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import com.eventqr.milestone.QuizQuestion;
import com.eventqr.milestone.QuizQuestionRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
class QuizScoringService {
    record QuizScore(int score, int maxScore) {
    }

    private final QuizQuestionRepository questions;

    QuizScoringService(QuizQuestionRepository questions) {
        this.questions = questions;
    }

    /** Every question needs an answer; an answer that is not the key, or not a choice at all, scores nothing. */
    QuizScore score(Long milestoneId, Map<String, String> answers) {
        List<QuizQuestion> all = questions.findByMilestoneIdOrderByQuestionId(milestoneId);
        Map<String, String> given = answers == null ? Map.of() : answers;
        boolean unanswered = all.stream().anyMatch(q -> given.get(String.valueOf(q.getQuestionId())) == null);
        if (unanswered) {
            throw ApiException.badRequest("UNANSWERED", "Answer every question before submitting.",
                    "Choose an answer for each question.");
        }
        int score = 0;
        int max = 0;
        for (QuizQuestion q : all) {
            max += q.getPoints();
            if (q.getCorrectAnswer().equals(given.get(String.valueOf(q.getQuestionId())).strip())) {
                score += q.getPoints();
            }
        }
        return new QuizScore(score, max);
    }
}
