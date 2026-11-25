package com.eventqr.core.registration;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QrCredentialRepository extends JpaRepository<QrCredential, Long> {
    Optional<QrCredential> findByRegistrationId(Long registrationId);
}
