package com.eventqr.participation;

import com.eventqr.integration.CurrentUser;
import com.eventqr.milestone.ProgressQueryService.MyMilestoneDto;
import com.eventqr.participation.MilestoneCompletionService.CompletionRequest;
import com.eventqr.participation.MilestoneCompletionService.CompletionResultDto;
import com.eventqr.participation.MilestoneCompletionService.MilestoneDetailDto;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class MilestoneCompletionController {
    private final MilestoneCompletionService service;

    MilestoneCompletionController(MilestoneCompletionService service) {
        this.service = service;
    }

    @GetMapping("/events/{eventId}/my-milestones")
    List<MyMilestoneDto> myMilestones(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.myMilestones(eventId, user);
    }

    @GetMapping("/milestones/{milestoneId}")
    MilestoneDetailDto detail(@PathVariable Long milestoneId, @AuthenticationPrincipal CurrentUser user) {
        return service.detail(milestoneId, user);
    }

    /** Quiz: {"answers": {"questionId": "choice"}}. Other activity: {}. */
    @PostMapping(value = "/milestones/{milestoneId}/completions", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    CompletionResultDto complete(@PathVariable Long milestoneId, @RequestBody(required = false) CompletionRequest req,
                                 @AuthenticationPrincipal CurrentUser user) {
        return service.complete(milestoneId, user, req, null);
    }

    /** Submission: multipart with a "file" part (PDF, JPG, PNG, DOC or DOCX, up to 10 MB). */
    @PostMapping(value = "/milestones/{milestoneId}/completions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    CompletionResultDto submit(@PathVariable Long milestoneId, @RequestPart(name = "file", required = false) MultipartFile file,
                               @AuthenticationPrincipal CurrentUser user) {
        return service.complete(milestoneId, user, null, file);
    }
}
