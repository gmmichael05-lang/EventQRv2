package com.eventqr.certificate;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CertificateDecisionRepository extends JpaRepository<CertificateDecision, Long> {
    Optional<CertificateDecision> findByRegistrationId(Long registrationId);

    @Query("select d from CertificateDecision d, EventRegistration r where r.registrationId = d.registrationId "
            + "and r.eventId = :eventId")
    List<CertificateDecision> ofEvent(Long eventId);
}
