package com.eventqr.milestone;

import com.eventqr.integration.CurrentUser;
import com.eventqr.milestone.ProgressQueryService.AttendeeProgressDto;
import com.eventqr.milestone.ProgressQueryService.MyProgressDto;
import com.eventqr.participation.ParticipationState;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProgressController {
    private final ProgressQueryService service;

    ProgressController(ProgressQueryService service) {
        this.service = service;
    }

    @GetMapping("/events/{eventId}/my-progress")
    MyProgressDto myProgress(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.forAttendee(eventId, user);
    }

    /** sort: progress_desc (default), progress_asc or name. */
    @GetMapping("/events/{eventId}/progress")
    List<AttendeeProgressDto> eventProgress(@PathVariable Long eventId,
                                            @RequestParam(required = false) ParticipationState status,
                                            @RequestParam(required = false) String q,
                                            @RequestParam(required = false) String sort,
                                            @AuthenticationPrincipal CurrentUser user) {
        return service.forOrganizer(eventId, user, status, q, sort);
    }
}
