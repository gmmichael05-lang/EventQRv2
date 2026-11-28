package com.eventqr.milestone;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventMilestoneSettingRepository extends JpaRepository<EventMilestoneSetting, Long> {
    Optional<EventMilestoneSetting> findByEventId(Long eventId);
}
