package com.eventqr.milestone;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "quiz_question")
public class QuizQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long questionId;
    private Long milestoneId;
    private String questionText;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> choices;
    private String correctAnswer;
    private int points;

    protected QuizQuestion() {
    }

    QuizQuestion(Long milestoneId, String questionText, List<String> choices, String correctAnswer, int points) {
        this.milestoneId = milestoneId;
        this.questionText = questionText;
        this.choices = choices;
        this.correctAnswer = correctAnswer;
        this.points = points;
    }

    public Long getMilestoneId() {
        return milestoneId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public String getQuestionText() {
        return questionText;
    }

    public List<String> getChoices() {
        return choices;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public int getPoints() {
        return points;
    }
}
