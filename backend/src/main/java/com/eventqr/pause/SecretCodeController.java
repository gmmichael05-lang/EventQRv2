package com.eventqr.pause;

import com.eventqr.integration.CurrentUser;
import com.eventqr.pause.SecretCodeService.SecretCodeStatusDto;
import com.eventqr.pause.SecretCodeService.SetCodeResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}/secret-code")
class SecretCodeController {
    record SetCodeRequest(String code, String confirm) {
    }

    private final SecretCodeService service;

    SecretCodeController(SecretCodeService service) {
        this.service = service;
    }

    @GetMapping("/status")
    SecretCodeStatusDto status(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.status(eventId, user);
    }

    @GetMapping("/current")
    SecretCodeStatusDto current(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.current(eventId, user);
    }

    @PutMapping
    SetCodeResponse set(@PathVariable Long eventId, @RequestBody SetCodeRequest req, @AuthenticationPrincipal CurrentUser user) {
        return service.setCode(eventId, req.code(), req.confirm(), user);
    }

    @PostMapping("/generate")
    SetCodeResponse generate(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.generate(eventId, user);
    }
}
