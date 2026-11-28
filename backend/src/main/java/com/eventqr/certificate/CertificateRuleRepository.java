package com.eventqr.certificate;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CertificateRuleRepository extends JpaRepository<CertificateRule, Long> {
    Optional<CertificateRule> findByEventId(Long eventId);
}
