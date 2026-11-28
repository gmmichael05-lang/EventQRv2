package com.eventqr.evaluation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EventQuestionnaireRepository extends JpaRepository<EventQuestionnaire, Long> {
    Optional<EventQuestionnaire> findByEventId(Long eventId);
}

interface QuestionnaireItemRepository extends JpaRepository<QuestionnaireItem, Long> {
    List<QuestionnaireItem> findAllByOrderByDisplayOrder();
}

interface QuestionnaireResponseRepository extends JpaRepository<QuestionnaireResponse, Long> {
    boolean existsByQuestionnaireIdAndUserId(Long questionnaireId, Long userId);

    List<QuestionnaireResponse> findByQuestionnaireId(Long questionnaireId);
}

interface QuestionnaireAnswerRepository extends JpaRepository<QuestionnaireAnswer, Long> {
    @Query("select a from QuestionnaireAnswer a, QuestionnaireResponse r where r.responseId = a.responseId "
            + "and r.questionnaireId = :questionnaireId")
    List<QuestionnaireAnswer> ofQuestionnaire(Long questionnaireId);
}
