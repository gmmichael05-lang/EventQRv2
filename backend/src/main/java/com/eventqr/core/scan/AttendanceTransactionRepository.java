package com.eventqr.core.scan;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AttendanceTransactionRepository extends JpaRepository<AttendanceTransaction, Long> {
    boolean existsByRegistrationId(Long registrationId);

    Optional<AttendanceTransaction> findByRegistrationId(Long registrationId);

    @Query("select t from AttendanceTransaction t join EventRegistration r on r.registrationId = t.registrationId "
            + "where r.eventId = :eventId")
    List<AttendanceTransaction> ofEvent(Long eventId);
}
