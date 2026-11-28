package com.eventqr.certificate;

import com.eventqr.certificate.CertificateRuleService.CertificateRuleDto;
import com.eventqr.certificate.CertificateRuleService.CertificateRuleRequest;
import com.eventqr.integration.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CertificateRuleController {
    private final CertificateRuleService service;

    CertificateRuleController(CertificateRuleService service) {
        this.service = service;
    }

    @GetMapping("/events/{eventId}/certificate-rules")
    CertificateRuleDto get(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.get(eventId, user);
    }

    @PutMapping("/events/{eventId}/certificate-rules")
    CertificateRuleDto save(@PathVariable Long eventId, @RequestBody CertificateRuleRequest req,
                            @AuthenticationPrincipal CurrentUser user) {
        return service.save(eventId, req, user);
    }
}
