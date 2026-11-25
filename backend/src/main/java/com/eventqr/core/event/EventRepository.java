package com.eventqr.core.event;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByOrganizerIdOrderByStartsAtDesc(Long organizerId);

    @Query("""
            select e from Event e where exists (select 1 from StaffAssignment s where s.eventId = e.eventId
            and s.staffUserId = :userId and s.assignmentStatus = 'ACTIVE') order by e.startsAt desc""")
    List<Event> assignedTo(Long userId);

    @Query("""
            select e from Event e where e.endsAt > :now or exists (select 1 from EventRegistration r
            where r.eventId = e.eventId and r.attendeeId = :userId) order by e.startsAt desc""")
    List<Event> openOrRegistered(Long userId, Instant now);
}
