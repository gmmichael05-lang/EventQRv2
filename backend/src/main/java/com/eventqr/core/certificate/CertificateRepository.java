package com.eventqr.core.certificate;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByRegistrationIdAndCertificateType(Long registrationId, String certificateType);

    List<Certificate> findByRegistrationIdOrderByIssuedAtAscCertificateIdAsc(Long registrationId);
}
