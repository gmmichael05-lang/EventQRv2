package com.eventqr.evaluation;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

enum UserGroup { ORGANIZER, MARSHAL, ATTENDEE }

enum Construct { PERCEIVED_USEFULNESS, PERCEIVED_EASE_OF_USE }

@Entity
@Table(name = "event_questionnaire")
class EventQuestionnaire {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long questionnaireId;
    Long eventId;
    String status;
    Long openedBy;
    Instant openedAt;

    protected EventQuestionnaire() {
    }

    EventQuestionnaire(Long eventId, Long openedBy, Instant openedAt) {
        this.eventId = eventId;
        this.status = "OPEN";
        this.openedBy = openedBy;
        this.openedAt = openedAt;
    }
}

@Entity
@Table(name = "questionnaire_item")
class QuestionnaireItem {
    @Id
    Long itemId;
    @Enumerated(EnumType.STRING)
    Construct construct;
    String itemText;
    int displayOrder;
}

@Entity
@Table(name = "questionnaire_response")
class QuestionnaireResponse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long responseId;
    Long questionnaireId;
    Long userId;
    @Enumerated(EnumType.STRING)
    UserGroup userGroup;
    boolean consentGiven;
    Instant submittedAt;

    protected QuestionnaireResponse() {
    }

    QuestionnaireResponse(Long questionnaireId, Long userId, UserGroup group, Instant at) {
        this.questionnaireId = questionnaireId;
        this.userId = userId;
        this.userGroup = group;
        this.consentGiven = true;
        this.submittedAt = at;
    }
}

@Entity
@Table(name = "questionnaire_answer")
class QuestionnaireAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long answerId;
    Long responseId;
    Long itemId;
    int rating;

    protected QuestionnaireAnswer() {
    }

    QuestionnaireAnswer(Long responseId, Long itemId, int rating) {
        this.responseId = responseId;
        this.itemId = itemId;
        this.rating = rating;
    }
}
