package com.eventqr.pause;

import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

/** Insert and read only (NFR-SEC-M08). */
public interface PauseActivityLogRepository extends Repository<PauseActivityEntry, Long> {
    PauseActivityEntry save(PauseActivityEntry entry);

    List<PauseActivityEntry> findByEventIdOrderByLogIdDesc(Long eventId);

    List<PauseActivityEntry> findByRegistrationIdOrderByLogId(Long registrationId);

    List<PauseActivityEntry> findByMarshalUserIdAndEventIdAndEntryTypeInOrderByLogIdDesc(Long marshalUserId, Long eventId,
                                                                                         Collection<EntryType> types,
                                                                                         Pageable page);

    List<PauseActivityEntry> findByActorUserIdAndEventIdAndMarshalUserIdNotNullOrderByLogIdDesc(Long actorUserId, Long eventId,
                                                                                               Pageable page);

    List<PauseActivityEntry> findByEventIdAndRegistrationIdInOrderByLogId(Long eventId, Collection<Long> registrationIds);
}
