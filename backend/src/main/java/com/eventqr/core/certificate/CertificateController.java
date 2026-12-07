package com.eventqr.core.certificate;

import com.eventqr.core.certificate.CertificateService.CertificateDto;
import com.eventqr.integration.CurrentUser;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CertificateController {
    private final CertificateService certificates;

    CertificateController(CertificateService certificates) {
        this.certificates = certificates;
    }

    @GetMapping("/registrations/{registrationId}/certificates")
    List<CertificateDto> list(@PathVariable Long registrationId, @AuthenticationPrincipal CurrentUser user) {
        return certificates.list(registrationId, user);
    }

    @GetMapping("/registrations/{registrationId}/certificate")
    CertificateDto get(@PathVariable Long registrationId, @AuthenticationPrincipal CurrentUser user) {
        return certificates.get(registrationId, user);
    }
}
