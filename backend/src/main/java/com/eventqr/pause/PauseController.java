package com.eventqr.pause;

import com.eventqr.integration.CurrentUser;
import com.eventqr.pause.PauseService.PauseResultDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PauseController {
    private final PauseService service;

    PauseController(PauseService service) {
        this.service = service;
    }

    /** 201 when paused now, 200 when already paused. */
    @PostMapping("/events/{eventId}/pause")
    ResponseEntity<PauseResultDto> pause(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        PauseResultDto result = service.pause(eventId, user);
        return ResponseEntity.status(result.alreadyPaused() ? HttpStatus.OK : HttpStatus.CREATED).body(result);
    }
}
