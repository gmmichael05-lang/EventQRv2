package com.eventqr.core.registration;

import com.eventqr.core.registration.RegistrationService.QrDto;
import com.eventqr.core.registration.RegistrationService.RegistrationDto;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.RegistrationInfo;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RegistrationController {
    private final RegistrationService registrations;

    RegistrationController(RegistrationService registrations) {
        this.registrations = registrations;
    }

    @PostMapping("/events/{eventId}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    RegistrationDto register(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return registrations.register(eventId, user);
    }

    @GetMapping("/events/{eventId}/registrations")
    List<RegistrationInfo> list(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return registrations.listForOrganizer(eventId, user);
    }

    @GetMapping("/me/registrations")
    List<RegistrationDto> mine(@AuthenticationPrincipal CurrentUser user) {
        return registrations.mine(user);
    }

    @GetMapping("/registrations/{registrationId}/qr")
    QrDto qr(@PathVariable Long registrationId, @AuthenticationPrincipal CurrentUser user) {
        return registrations.qr(registrationId, user);
    }
}
