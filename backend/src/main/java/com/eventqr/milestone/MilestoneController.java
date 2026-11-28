package com.eventqr.milestone;

import com.eventqr.integration.CurrentUser;
import com.eventqr.milestone.MilestoneDtos.MilestoneRequest;
import com.eventqr.milestone.MilestoneDtos.MilestoneSetDto;
import com.eventqr.milestone.MilestoneDtos.SavedMilestoneDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}/milestones")
class MilestoneController {
    private final MilestoneConfigurationService service;

    MilestoneController(MilestoneConfigurationService service) {
        this.service = service;
    }

    @GetMapping
    MilestoneSetDto list(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.list(eventId, user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SavedMilestoneDto create(@PathVariable Long eventId, @RequestBody MilestoneRequest req,
                             @AuthenticationPrincipal CurrentUser user) {
        return service.create(eventId, req, user);
    }

    @PutMapping("/{milestoneId}")
    SavedMilestoneDto update(@PathVariable Long eventId, @PathVariable Long milestoneId, @RequestBody MilestoneRequest req,
                             @AuthenticationPrincipal CurrentUser user) {
        return service.update(eventId, milestoneId, req, user);
    }

    @DeleteMapping("/{milestoneId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long eventId, @PathVariable Long milestoneId, @AuthenticationPrincipal CurrentUser user) {
        service.delete(eventId, milestoneId, user);
    }
}
