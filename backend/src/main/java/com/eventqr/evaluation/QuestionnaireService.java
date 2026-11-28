package com.eventqr.evaluation;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.evaluation.RatingAggregator.RatingSummary;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M14. */
@Service
class QuestionnaireService {
    record ItemDto(Long itemId, Construct construct, String itemText) {
    }

    /** status: NOT_OPEN or OPEN. userGroup is null for someone who did not take part. */
    record QuestionnaireDto(String eventName, String status, boolean alreadyAnswered, UserGroup userGroup,
                            List<ItemDto> items) {
    }

    record ResponseRequest(Boolean consent, Map<String, Integer> ratings) {
    }

    record ResultsDto(String status, int responses, RatingAggregator.GroupMeans overall,
                      Map<UserGroup, RatingAggregator.GroupMeans> groups) {
    }

    private final EventReader events;
    private final EventAccessChecker access;
    private final EventQuestionnaireRepository questionnaires;
    private final QuestionnaireItemRepository items;
    private final QuestionnaireResponseRepository responses;
    private final QuestionnaireAnswerRepository answers;
    private final RespondentGroupResolver groups;
    private final RatingAggregator aggregator;
    private final Clock clock;

    QuestionnaireService(EventReader events, EventAccessChecker access, EventQuestionnaireRepository questionnaires,
                         QuestionnaireItemRepository items, QuestionnaireResponseRepository responses,
                         QuestionnaireAnswerRepository answers, RespondentGroupResolver groups,
                         RatingAggregator aggregator, Clock clock) {
        this.events = events;
        this.access = access;
        this.questionnaires = questionnaires;
        this.items = items;
        this.responses = responses;
        this.answers = answers;
        this.groups = groups;
        this.aggregator = aggregator;
        this.clock = clock;
    }

    @Transactional
    QuestionnaireDto open(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        if (!event.hasEnded(clock.instant())) {
            throw ApiException.conflict("EVENT_NOT_ENDED", "Available after the event.",
                    "Open the questionnaire after the event ends.");
        }
        if (questionnaires.findByEventId(eventId).isEmpty()) {
            questionnaires.save(new EventQuestionnaire(eventId, user.userId(), clock.instant()));
        }
        return get(eventId, user);
    }

    @Transactional(readOnly = true)
    QuestionnaireDto get(Long eventId, CurrentUser user) {
        EventInfo event = events.require(eventId);
        var q = questionnaires.findByEventId(eventId);
        UserGroup group = groups.groupOf(user.userId(), event).orElse(null);
        boolean answered = q.isPresent() && responses.existsByQuestionnaireIdAndUserId(q.get().questionnaireId, user.userId());
        return new QuestionnaireDto(event.eventName(), q.isPresent() ? "OPEN" : "NOT_OPEN", answered, group,
                q.isPresent() ? items.findAllByOrderByDisplayOrder().stream()
                        .map(i -> new ItemDto(i.itemId, i.construct, i.itemText)).toList() : List.of());
    }

    @Transactional
    void respond(Long eventId, ResponseRequest req, CurrentUser user) {
        EventInfo event = events.require(eventId);
        EventQuestionnaire q = questionnaires.findByEventId(eventId)
                .orElseThrow(() -> ApiException.conflict("NOT_OPEN", "The questionnaire is not open yet.", "Check again later."));
        UserGroup group = groups.groupOf(user.userId(), event).orElseThrow(() -> ApiException.forbidden("NOT_A_PARTICIPANT",
                "Only the organizer, marshals and attendees of this event can answer.", "No action is needed."));
        if (!Boolean.TRUE.equals(req.consent())) {
            throw ApiException.invalidField("consent", "Agree to take part before submitting, or leave without answering.");
        }
        if (responses.existsByQuestionnaireIdAndUserId(q.questionnaireId, user.userId())) {
            throw ApiException.conflict("ALREADY_ANSWERED", "You have already answered this questionnaire.",
                    "Thank you; no action is needed.");
        }
        Map<String, Integer> ratings = req.ratings() == null ? Map.of() : req.ratings();
        List<QuestionnaireItem> all = items.findAllByOrderByDisplayOrder();
        long unanswered = all.stream().filter(i -> {
            Integer r = ratings.get(String.valueOf(i.itemId));
            return r == null || r < 1 || r > 5;
        }).count();
        if (unanswered > 0) {
            throw ApiException.badRequest("UNANSWERED", unanswered + (unanswered == 1 ? " item still needs" : " items still need")
                    + " an answer.", "Rate every statement from 1 to 5.");
        }
        QuestionnaireResponse saved = responses.save(new QuestionnaireResponse(q.questionnaireId, user.userId(), group,
                clock.instant()));
        all.forEach(i -> answers.save(new QuestionnaireAnswer(saved.responseId, i.itemId, ratings.get(String.valueOf(i.itemId)))));
    }

    @Transactional(readOnly = true)
    ResultsDto results(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        var q = questionnaires.findByEventId(eventId);
        if (q.isEmpty()) {
            RatingSummary empty = aggregator.means(List.of(), List.of(), items.findAll());
            return new ResultsDto("NOT_OPEN", 0, empty.overall(), empty.groups());
        }
        Long id = q.get().questionnaireId;
        RatingSummary s = aggregator.means(responses.findByQuestionnaireId(id), answers.ofQuestionnaire(id), items.findAll());
        return new ResultsDto("OPEN", s.responses(), s.overall(), s.groups());
    }
}
