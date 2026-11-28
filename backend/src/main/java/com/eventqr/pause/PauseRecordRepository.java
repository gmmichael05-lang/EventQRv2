package com.eventqr.pause;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PauseRecordRepository extends JpaRepository<PauseRecord, Long> {
    @Query("select p from PauseRecord p where p.registrationId = :registrationId and p.status = 'OPEN'")
    Optional<PauseRecord> findOpen(Long registrationId);

    @Query("select p from PauseRecord p, EventRegistration r where r.registrationId = p.registrationId "
            + "and r.eventId = :eventId and p.status = 'OPEN'")
    List<PauseRecord> openOfEvent(Long eventId);

    @Query("select p from PauseRecord p, EventRegistration r where r.registrationId = p.registrationId "
            + "and r.eventId = :eventId order by p.pausedAt")
    List<PauseRecord> ofEvent(Long eventId);
}
