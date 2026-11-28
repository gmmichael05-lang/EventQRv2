package com.eventqr.milestone;

import com.eventqr.milestone.MilestoneDtos.QuestionRequest;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class QuizQuestionService {
    private final QuizQuestionRepository questions;

    QuizQuestionService(QuizQuestionRepository questions) {
        this.questions = questions;
    }

    /** Replaces the questions and returns the maximum score. */
    int saveQuestions(Long milestoneId, List<QuestionRequest> requests) {
        questions.deleteByMilestoneId(milestoneId);
        questions.flush();
        int max = 0;
        for (QuestionRequest q : requests == null ? List.<QuestionRequest>of() : requests) {
            int points = q.points() == null ? 1 : q.points();
            questions.save(new QuizQuestion(milestoneId, q.questionText().strip(),
                    q.choices().stream().map(String::strip).toList(), q.correctAnswer().strip(), points));
            max += points;
        }
        return max;
    }

    int maxScore(Long milestoneId) {
        return questions.findByMilestoneIdOrderByQuestionId(milestoneId).stream().mapToInt(QuizQuestion::getPoints).sum();
    }
}
