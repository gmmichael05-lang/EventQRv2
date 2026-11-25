package com.eventqr.core.certificate;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByRegistrationId(Long registrationId);
}
