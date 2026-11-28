package com.eventqr.evaluation;

import com.eventqr.evaluation.QuestionnaireService.QuestionnaireDto;
import com.eventqr.evaluation.QuestionnaireService.ResponseRequest;
import com.eventqr.evaluation.QuestionnaireService.ResultsDto;
import com.eventqr.integration.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}/questionnaire")
class QuestionnaireController {
    private final QuestionnaireService service;

    QuestionnaireController(QuestionnaireService service) {
        this.service = service;
    }

    @PostMapping("/open")
    QuestionnaireDto open(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.open(eventId, user);
    }

    @GetMapping
    QuestionnaireDto get(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.get(eventId, user);
    }

    /** ratings: {"itemId": 1-5} for every item; consent must be true. */
    @PostMapping("/responses")
    @ResponseStatus(HttpStatus.CREATED)
    void respond(@PathVariable Long eventId, @RequestBody ResponseRequest req, @AuthenticationPrincipal CurrentUser user) {
        service.respond(eventId, req, user);
    }

    @GetMapping("/results")
    ResultsDto results(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.results(eventId, user);
    }
}
