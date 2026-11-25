package com.eventqr.core.scan;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EntryTransactionRepository extends JpaRepository<EntryTransaction, Long> {
    boolean existsByRegistrationId(Long registrationId);

    Optional<EntryTransaction> findByRegistrationId(Long registrationId);

    @Query("select t from EntryTransaction t join EventRegistration r on r.registrationId = t.registrationId "
            + "where r.eventId = :eventId")
    List<EntryTransaction> ofEvent(Long eventId);
}
