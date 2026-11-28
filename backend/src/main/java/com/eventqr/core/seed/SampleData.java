package com.eventqr.core.seed;

import com.eventqr.core.event.Event;
import com.eventqr.core.event.EventRepository;
import com.eventqr.core.registration.EventRegistration;
import com.eventqr.core.registration.RegistrationService;
import com.eventqr.core.scan.EntryTransaction;
import com.eventqr.core.scan.EntryTransactionRepository;
import com.eventqr.core.scan.PurposeType;
import com.eventqr.core.scan.ScanPurpose;
import com.eventqr.core.scan.ScanPurposeRepository;
import com.eventqr.core.staff.StaffAssignment;
import com.eventqr.core.staff.StaffAssignmentRepository;
import com.eventqr.core.user.UserAccount;
import com.eventqr.core.user.UserAccountRepository;
import com.eventqr.integration.UserRole;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** One organizer, three staff, six attendees, and one event in each phase. */
@Component
public class SampleData {
    private static final String DOMAIN = "@eventqr.test";

    private final UserAccountRepository users;
    private final EventRepository events;
    private final ScanPurposeRepository purposes;
    private final StaffAssignmentRepository staff;
    private final RegistrationService registrations;
    private final EntryTransactionRepository entries;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final ApplicationEventPublisher publisher;

    SampleData(UserAccountRepository users, EventRepository events, ScanPurposeRepository purposes,
               StaffAssignmentRepository staff, RegistrationService registrations,
               EntryTransactionRepository entries, PasswordEncoder passwords, Clock clock,
               ApplicationEventPublisher publisher) {
        this.users = users;
        this.events = events;
        this.purposes = purposes;
        this.staff = staff;
        this.registrations = registrations;
        this.entries = entries;
        this.passwords = passwords;
        this.clock = clock;
        this.publisher = publisher;
    }

    @Transactional
    public void create(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalStateException("Set EVENTQR_SEED_PASSWORD to at least 8 characters to create sample data");
        }
        if (users.existsByEmail("organizer" + DOMAIN)) {
            return;
        }
        String hash = passwords.encode(password);
        Instant now = clock.instant();
        UserAccount organizer = user("organizer", "Olivia Reyes", UserRole.ORGANIZER, hash, now);
        List<UserAccount> crew = List.of(
                user("maria", "Maria Santos", UserRole.STAFF, hash, now),
                user("lea", "Lea Tan", UserRole.STAFF, hash, now),
                user("sam", "Sam Cruz", UserRole.STAFF, hash, now));
        List<UserAccount> attendees = List.of(
                user("john", "John Doe", UserRole.ATTENDEE, hash, now),
                user("alex", "Alex Reyes", UserRole.ATTENDEE, hash, now),
                user("paolo", "Paolo Rivera", UserRole.ATTENDEE, hash, now),
                user("nina", "Nina Lim", UserRole.ATTENDEE, hash, now),
                user("carl", "Carl Uy", UserRole.ATTENDEE, hash, now),
                user("grace", "Grace Ong", UserRole.ATTENDEE, hash, now));

        Instant today = now.truncatedTo(java.time.temporal.ChronoUnit.HOURS);
        Map<String, Long> made = new LinkedHashMap<>();
        made.put("ended", event(organizer, crew, attendees, "Cloud Career Seminar", "Room 301",
                today.minus(Duration.ofDays(2)), today.minus(Duration.ofDays(2)).plus(Duration.ofHours(6)), now));
        made.put("running", event(organizer, crew, attendees, "Annual Tech Summit", "Main Auditorium, Building A",
                today.minus(Duration.ofHours(1)), today.plus(Duration.ofHours(10)), now));
        made.put("upcoming", event(organizer, crew, attendees, "Student Research Day", "Innovation Hall",
                today.plus(Duration.ofDays(7)), today.plus(Duration.ofDays(7)).plus(Duration.ofHours(8)), now));
        made.put("endedWithMilestones", event(organizer, crew, attendees, "Hackathon Finals", "Engineering Lab",
                today.minus(Duration.ofDays(1)), today.minus(Duration.ofDays(1)).plus(Duration.ofHours(8)), now));
        Map<String, Long> people = new LinkedHashMap<>();
        people.put("organizer", organizer.getUserId());
        crew.forEach(c -> people.put(c.getEmail().replace(DOMAIN, ""), c.getUserId()));
        attendees.forEach(a -> people.put(a.getEmail().replace(DOMAIN, ""), a.getUserId()));
        publisher.publishEvent(new SampleDataCreated(made, people));
    }

    /** Lets the extension add its own sample data to the same events. */
    public record SampleDataCreated(Map<String, Long> events, Map<String, Long> users) {
    }

    private UserAccount user(String name, String fullName, UserRole role, String hash, Instant now) {
        return users.save(new UserAccount(name + DOMAIN, hash, fullName, role, now));
    }

    private Long event(UserAccount organizer, List<UserAccount> crew, List<UserAccount> attendees, String name,
                       String venue, Instant startsAt, Instant endsAt, Instant now) {
        Event event = new Event(organizer.getUserId(), now);
        event.describe(name, "Sample event.", venue, startsAt, endsAt);
        events.save(event);
        Long id = event.getEventId();
        purposes.save(new ScanPurpose(id, "Entry", PurposeType.ENTRY));
        purposes.save(new ScanPurpose(id, "Attendance", PurposeType.ATTENDANCE));
        purposes.save(new ScanPurpose(id, "Sponsor booth", PurposeType.VISIT));
        crew.forEach(c -> staff.save(new StaffAssignment(id, c.getUserId(), now)));
        boolean past = endsAt.isBefore(now);
        for (int i = 0; i < attendees.size(); i++) {
            EventRegistration r = registrations.create(attendees.get(i).getUserId(), id, now);
            // In the ended event everyone but the last person attended.
            if (past && i < attendees.size() - 1) {
                r.enter();
                entries.save(new EntryTransaction(r.getRegistrationId(), crew.get(0).getUserId(), startsAt));
            }
        }
        return id;
    }
}
