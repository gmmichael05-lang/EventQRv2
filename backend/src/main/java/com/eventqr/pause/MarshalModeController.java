package com.eventqr.pause;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.pause.MarshalModeService.AttendeePauseStatusDto;
import com.eventqr.pause.MarshalModeService.PauseCheckDto;
import com.eventqr.pause.MarshalModeService.RecentActionDto;
import com.eventqr.pause.MarshalModeService.ResumeResultDto;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Every action carries the scanned QR value, which the server verifies again; durationMs is scan-to-action time. */
@RestController
@RequestMapping("/marshal/events/{eventId}")
class MarshalModeController {
    record LookupRequest(String qrValue, Long durationMs) {
    }

    record ResumeRequest(String qrValue, String code, Long durationMs) {
    }

    private final MarshalModeService service;

    MarshalModeController(MarshalModeService service) {
        this.service = service;
    }

    @PostMapping("/lookup")
    AttendeePauseStatusDto lookup(@PathVariable Long eventId, @RequestBody LookupRequest req,
                                  @AuthenticationPrincipal CurrentUser user) {
        return service.lookup(eventId, required(req.qrValue()), user);
    }

    @PostMapping("/pause-checks")
    PauseCheckDto check(@PathVariable Long eventId, @RequestBody LookupRequest req, @AuthenticationPrincipal CurrentUser user) {
        return service.checkPause(eventId, required(req.qrValue()), req.durationMs(), user);
    }

    @PostMapping("/resumes")
    ResumeResultDto resume(@PathVariable Long eventId, @RequestBody ResumeRequest req,
                           @AuthenticationPrincipal CurrentUser user) {
        return service.resume(eventId, required(req.qrValue()), req.code() == null ? "" : req.code(), req.durationMs(), user);
    }

    @PostMapping("/exit-without-pause")
    @ResponseStatus(HttpStatus.CREATED)
    void exitWithoutPause(@PathVariable Long eventId, @RequestBody LookupRequest req, @AuthenticationPrincipal CurrentUser user) {
        service.exitWithoutPause(eventId, required(req.qrValue()), req.durationMs(), user);
    }

    @GetMapping("/recent")
    List<RecentActionDto> recent(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.recent(eventId, user);
    }

    private static String required(String qr) {
        if (qr == null || qr.isBlank()) {
            throw ApiException.invalidField("qrValue", "Scan the attendee's QR code.");
        }
        return qr;
    }
}
