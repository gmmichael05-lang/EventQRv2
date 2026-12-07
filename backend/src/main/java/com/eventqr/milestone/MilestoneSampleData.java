package com.eventqr.milestone;

import com.eventqr.core.seed.SampleData.SampleDataCreated;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Milestones for the sample events. Annual Tech Summit (running): three ready milestones, Maria is marshal, John and
 * Alex have checked in and John finished the keynote. Student Research Day (upcoming): milestones on, still a draft.
 * Hackathon Finals (ended): results to finalize, including Carl, who paused and never resumed.
 * The event code is set only when eventqr.seed.event-code is given.
 */
@Component
class MilestoneSampleData {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final String eventCode;

    MilestoneSampleData(JdbcTemplate jdbc, PasswordEncoder encoder, @Value("${eventqr.seed.event-code:}") String eventCode) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.eventCode = eventCode;
    }

    @EventListener
    void onSampleData(SampleDataCreated created) {
        Map<String, Long> e = created.events();
        Map<String, Long> u = created.users();
        Long organizer = u.get("organizer");

        Long summit = e.get("running");
        Instant start = time("select starts_at from eventqr.event where event_id = ?", summit);
        setting(summit, "READY", organizer);
        long keynote = milestone(summit, "Attend opening keynote", "OTHER_ACTIVITY", 20, false, null, null, 0);
        long quiz = milestone(summit, "Tech Trivia Quiz", "QUIZ", 50, true, 2, 80, 1);
        question(quiz, "Which protocol secures traffic between a browser and a web server?",
                "[\"HTTP\", \"HTTPS\", \"FTP\", \"SMTP\"]", "HTTPS");
        question(quiz, "What does CPU stand for?",
                "[\"Central Processing Unit\", \"Computer Personal Unit\", \"Central Program Utility\"]",
                "Central Processing Unit");
        milestone(summit, "Submit project reflection", "SUBMISSION", 30, false, null, null, 2);
        marshal(summit, u.get("maria"), organizer);
        code(summit, organizer);
        for (String name : new String[]{"john", "alex"}) {
            long reg = registration(summit, u.get(name));
            jdbc.update("insert into eventqr.entry_transaction(registration_id, scanned_by, scanned_at) values (?,?,?)",
                    reg, u.get("lea"), ts(start.plus(Duration.ofMinutes(5))));
            jdbc.update("update eventqr.event_registration set current_event_status = 'ENTERED' where registration_id = ?", reg);
            participation(reg, "ACTIVE", 0, start.plus(Duration.ofMinutes(5)));
        }
        long john = registration(summit, u.get("john"));
        completion(keynote, john, start.plus(Duration.ofMinutes(40)), null);
        jdbc.update("update eventqr.participation_status set progress_pct = 20 where registration_id = ?", john);

        Long research = e.get("upcoming");
        setting(research, "DRAFT", organizer);
        milestone(research, "Present your poster", "OTHER_ACTIVITY", 60, false, null, null, 0);
        marshal(research, u.get("lea"), organizer);

        Long hackathon = e.get("endedWithMilestones");
        Instant hStart = time("select starts_at from eventqr.event where event_id = ?", hackathon);
        setting(hackathon, "READY", organizer);
        long checkIn = milestone(hackathon, "Team check-in", "OTHER_ACTIVITY", 30, false, null, null, 0);
        long finalQuiz = milestone(hackathon, "Final quiz", "QUIZ", 40, true, 2, 80, 1);
        question(finalQuiz, "Which HTTP status means Not Found?", "[\"200\", \"404\", \"500\"]", "404");
        question(finalQuiz, "Which data structure is first in, first out?", "[\"Stack\", \"Queue\", \"Tree\"]", "Queue");
        long upload = milestone(hackathon, "Project upload", "SUBMISSION", 30, false, null, null, 2);
        marshal(hackathon, u.get("maria"), organizer);
        long j = registration(hackathon, u.get("john"));
        long a = registration(hackathon, u.get("alex"));
        long p = registration(hackathon, u.get("paolo"));
        long n = registration(hackathon, u.get("nina"));
        long c = registration(hackathon, u.get("carl"));
        Instant t = hStart.plus(Duration.ofHours(1));
        completion(checkIn, j, t, null);
        completion(finalQuiz, j, t.plus(Duration.ofHours(1)), 2);
        completion(upload, j, t.plus(Duration.ofHours(2)), null);
        participation(j, "ACTIVE", 100, hStart);
        completion(checkIn, a, t, null);
        completion(finalQuiz, a, t.plus(Duration.ofHours(1)), 1);
        participation(a, "ACTIVE", 70, hStart);
        completion(checkIn, p, t, null);
        participation(p, "ACTIVE", 30, hStart);
        participation(n, "ACTIVE", 0, hStart);
        completion(checkIn, c, t, null);
        participation(c, "PAUSED", 30, hStart);
        Instant paused = t.plus(Duration.ofMinutes(30));
        long pause = jdbc.queryForObject("insert into eventqr.pause_record(registration_id, paused_at, progress_at_pause, "
                + "check_status, status) values (?,?,30,'PENDING','OPEN') returning pause_id", Long.class, c, ts(paused));
        jdbc.update("insert into eventqr.pause_activity_log(event_id, registration_id, pause_id, actor_user_id, entry_type, "
                        + "result, detail, created_at) values (?,?,?,?,'PAUSE','ACCEPTED','Requested by attendee',?)",
                hackathon, c, pause, u.get("carl"), ts(paused));
    }

    private void setting(Long eventId, String status, Long by) {
        jdbc.update("insert into eventqr.event_milestone_setting(event_id, milestones_enabled, set_status, updated_by, "
                + "updated_at) values (?,true,?,?,now())", eventId, status, by);
    }

    private long milestone(Long eventId, String name, String type, int weight, boolean graded, Integer max, Integer min,
                           int order) {
        return jdbc.queryForObject("insert into eventqr.milestone(event_id, name, description, milestone_type, weight_pct, "
                        + "is_graded, max_score, excellence_min_score_pct, display_order) values (?,?,?,?,?,?,?,?,?) "
                        + "returning milestone_id", Long.class, eventId, name, "Sample milestone.", type, weight, graded,
                max, min, order);
    }

    private void question(long milestoneId, String text, String choicesJson, String correct) {
        jdbc.update("insert into eventqr.quiz_question(milestone_id, question_text, choices, correct_answer, points) "
                + "values (?,?,cast(? as jsonb),?,1)", milestoneId, text, choicesJson, correct);
    }

    private void marshal(Long eventId, Long staffUserId, Long by) {
        jdbc.update("insert into eventqr.marshal_assignment(staff_assignment_id, event_id, status, assigned_by, assigned_at) "
                + "select assignment_id, event_id, 'ACTIVE', ?, now() from eventqr.staff_assignment "
                + "where event_id = ? and staff_user_id = ?", by, eventId, staffUserId);
    }

    private void code(Long eventId, Long by) {
        if (eventCode != null && eventCode.matches("[A-Za-z0-9]{6,12}")) {
            jdbc.update("insert into eventqr.event_secret_code(event_id, code_hash, code_plain, is_active, set_by, set_at) "
                    + "values (?,?,?,true,?,now())", eventId, encoder.encode(eventCode), eventCode, by);
        }
    }

    private long registration(Long eventId, Long attendeeId) {
        return jdbc.queryForObject("select registration_id from eventqr.event_registration where event_id = ? "
                + "and attendee_id = ?", Long.class, eventId, attendeeId);
    }

    private void participation(long registrationId, String status, int progress, Instant activatedAt) {
        jdbc.update("insert into eventqr.participation_status(registration_id, status, progress_pct, activated_at, updated_at) "
                + "values (?,?,?,?,now()) on conflict (registration_id) do update set status = excluded.status, "
                + "progress_pct = excluded.progress_pct", registrationId, status, progress, ts(activatedAt));
    }

    private void completion(long milestoneId, long registrationId, Instant at, Integer score) {
        jdbc.update("insert into eventqr.milestone_completion(milestone_id, registration_id, completed_at, score, "
                        + "submission_ref, source, counted) values (?,?,?,?,?,'IN_APP',true)", milestoneId, registrationId,
                ts(at), score, score == null ? "sample.pdf" : null);
    }

    private Instant time(String sql, Long id) {
        return jdbc.queryForObject(sql, Timestamp.class, id).toInstant();
    }

    private static Timestamp ts(Instant at) {
        return Timestamp.from(at);
    }
}
