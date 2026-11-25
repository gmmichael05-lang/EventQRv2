package com.eventqr.core.registration;

import com.eventqr.integration.RegistrationInfo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {
    String INFO = """
            select new com.eventqr.integration.RegistrationInfo(r.registrationId, r.attendeeId, r.eventId,
            u.fullName, u.email) from EventRegistration r join UserAccount u on u.userId = r.attendeeId
            """;

    List<EventRegistration> findByAttendeeId(Long attendeeId);

    Optional<EventRegistration> findByEventIdAndAttendeeId(Long eventId, Long attendeeId);

    boolean existsByEventIdAndAttendeeId(Long eventId, Long attendeeId);

    /** Serializes scans and certificates for one attendee. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from EventRegistration r where r.registrationId = :id")
    Optional<EventRegistration> lock(Long id);

    @Query(INFO + "where r.registrationId = :id")
    Optional<RegistrationInfo> info(Long id);

    @Query(INFO + "where r.eventId = :eventId and r.attendeeId = :attendeeId")
    Optional<RegistrationInfo> info(Long eventId, Long attendeeId);

    @Query(INFO + "where r.eventId = :eventId order by u.fullName, r.registrationId")
    List<RegistrationInfo> listByEvent(Long eventId);

    @Query(INFO + "join QrCredential q on q.registrationId = r.registrationId "
            + "where q.qrValue = :qrValue and r.eventId = :eventId")
    Optional<RegistrationInfo> byQr(String qrValue, Long eventId);
}
