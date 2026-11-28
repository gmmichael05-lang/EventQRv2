package com.eventqr.participation;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ParticipationStatusRepository extends JpaRepository<ParticipationStatus, Long> {
    Optional<ParticipationStatus> findByRegistrationId(Long registrationId);

    @Modifying
    @Query(value = "insert into eventqr.participation_status(registration_id, status, progress_pct, updated_at) "
            + "values (:registrationId, 'NOT_STARTED', 0, :now) on conflict (registration_id) do nothing", nativeQuery = true)
    void createIfMissing(Long registrationId, Instant now);

    /** Completions, pauses and resumes of one attendee take this lock, so they happen one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ParticipationStatus p where p.registrationId = :registrationId")
    Optional<ParticipationStatus> lock(Long registrationId);

    @Query("select p from ParticipationStatus p, EventRegistration r where r.registrationId = p.registrationId "
            + "and r.eventId = :eventId")
    List<ParticipationStatus> ofEvent(Long eventId);
}
