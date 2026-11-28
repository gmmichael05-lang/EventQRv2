package com.eventqr.pause;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EventSecretCodeRepository extends JpaRepository<EventSecretCode, Long> {
    @Query("select c from EventSecretCode c where c.eventId = :eventId and c.active = true")
    Optional<EventSecretCode> findActive(Long eventId);
}
