package com.eventqr.pause;

import com.eventqr.integration.CurrentUser;
import com.eventqr.pause.PauseHistoryQueryService.PauseHistoryDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PauseHistoryController {
    private final PauseHistoryQueryService service;

    PauseHistoryController(PauseHistoryQueryService service) {
        this.service = service;
    }

    /** Newest first. */
    @GetMapping("/events/{eventId}/pause-history")
    PauseHistoryDto history(@PathVariable Long eventId,
                            @RequestParam(required = false) EntryType type,
                            @RequestParam(required = false) LogResult result,
                            @RequestParam(required = false) Long marshalUserId,
                            @RequestParam(required = false) Long registrationId,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "50") int size,
                            @AuthenticationPrincipal CurrentUser user) {
        return service.query(eventId, user, type, result, marshalUserId, registrationId, page, size);
    }
}
