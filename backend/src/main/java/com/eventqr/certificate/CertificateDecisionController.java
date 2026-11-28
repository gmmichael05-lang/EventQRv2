package com.eventqr.certificate;

import com.eventqr.certificate.CertificateDecisionService.FinalizeResultDto;
import com.eventqr.certificate.CertificateDecisionService.PreviewDto;
import com.eventqr.integration.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}/certificate-decisions")
class CertificateDecisionController {
    private final CertificateDecisionService service;

    CertificateDecisionController(CertificateDecisionService service) {
        this.service = service;
    }

    @GetMapping("/preview")
    PreviewDto preview(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.preview(eventId, user);
    }

    @PostMapping("/finalize")
    FinalizeResultDto finalizeAll(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.finalizeAll(eventId, user);
    }

    @PostMapping("/retry")
    FinalizeResultDto retry(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.retry(eventId, user);
    }
}
