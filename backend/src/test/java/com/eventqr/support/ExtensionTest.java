package com.eventqr.support;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

/**
 * A running event with milestones on and ready: an activity (20%), a graded quiz (50%, two questions of one point)
 * and a submission (30%). a@x.com has entered; b@x.com is registered but has not. marshal@x.com is a marshal,
 * staff@x.com is plain staff. The event code is {@link #CODE}.
 */
public abstract class ExtensionTest extends IntegrationTest {
    protected static final String CODE = "Resume42";

    protected long organizer, staffUser, marshalUser, attendee, attendee2;
    protected long event, registration, registration2, staffAssignment, marshalStaffAssignment, marshalAssignment;
    protected long activity, quiz, submission, q1, q2;

    protected void runningEventWithMilestones() {
        organizer = user("org@x.com", "ORGANIZER");
        user("org2@x.com", "ORGANIZER");
        staffUser = user("staff@x.com", "STAFF");
        marshalUser = user("marshal@x.com", "STAFF");
        attendee = user("a@x.com", "ATTENDEE");
        attendee2 = user("b@x.com", "ATTENDEE");
        event = running(organizer);
        registration = registration(attendee, event);
        registration2 = registration(attendee2, event);
        staffAssignment = staff(event, staffUser);
        marshalStaffAssignment = staff(event, marshalUser);
        marshalAssignment = marshal(marshalStaffAssignment, event);
        entered(registration, staffUser);
        activity = milestone(event, "Attend opening keynote", "OTHER_ACTIVITY", 20, null, null, false, null);
        quiz = milestone(event, "Tech Trivia Quiz", "QUIZ", 50, null, null, true, 2);
        q1 = question(quiz, "Which protocol secures web traffic?", List.of("HTTP", "HTTPS", "FTP"), "HTTPS");
        q2 = question(quiz, "What does CPU stand for?", List.of("Central Processing Unit", "Computer Personal Unit"),
                "Central Processing Unit");
        submission = milestone(event, "Submit project reflection", "SUBMISSION", 30, null, null, false, null);
        milestoneSetting(event, true, "READY");
        secretCode(event, CODE);
    }

    protected void milestoneSetting(long eventId, boolean enabled, String status) {
        jdbc.update("insert into eventqr.event_milestone_setting(event_id, milestones_enabled, set_status, updated_at) "
                + "values (?,?,?,now()) on conflict (event_id) do update set milestones_enabled = excluded.milestones_enabled, "
                + "set_status = excluded.set_status", eventId, enabled, status);
    }

    protected long milestone(long eventId, String name, String type, int weight, Instant open, Instant close,
                             boolean graded, Integer maxScore) {
        return insert("insert into eventqr.milestone(event_id, name, milestone_type, weight_pct, open_at, close_at, "
                        + "is_graded, max_score, display_order) values (?,?,?,?,?,?,?,?,"
                        + "(select count(*) from eventqr.milestone where event_id = ?)) returning milestone_id",
                eventId, name, type, weight, ts(open), ts(close), graded, maxScore, eventId);
    }

    protected long question(long milestoneId, String text, List<String> choices, String correct) {
        try {
            return insert("insert into eventqr.quiz_question(milestone_id, question_text, choices, correct_answer, points) "
                    + "values (?,?,cast(? as jsonb),?,1) returning question_id", milestoneId, text,
                    json.writeValueAsString(choices), correct);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    protected long marshal(long staffAssignmentId, long eventId) {
        return insert("insert into eventqr.marshal_assignment(staff_assignment_id, event_id, status, assigned_by, assigned_at) "
                        + "values (?,?,'ACTIVE',(select organizer_id from eventqr.event where event_id = ?),now()) "
                        + "returning marshal_assignment_id", staffAssignmentId, eventId, eventId);
    }

    protected void secretCode(long eventId, String code) {
        jdbc.update("insert into eventqr.event_secret_code(event_id, code_hash, is_active, set_by, set_at) "
                        + "values (?,?,true,(select organizer_id from eventqr.event where event_id = ?),now())",
                eventId, new BCryptPasswordEncoder(4).encode(code), eventId);
    }

    protected void minScore(long milestoneId, int pct) {
        jdbc.update("update eventqr.milestone set excellence_min_score_pct = ? where milestone_id = ?", pct, milestoneId);
    }

    protected void threshold(long eventId, Integer pct) {
        jdbc.update("insert into eventqr.certificate_rule(event_id, participation_threshold_pct, updated_at) values (?,?,now()) "
                + "on conflict (event_id) do update set participation_threshold_pct = excluded.participation_threshold_pct",
                eventId, pct);
    }

    // ---- actions through the API

    protected ResultActions complete(String email, long milestoneId) throws Exception {
        return post("/milestones/" + milestoneId + "/completions", email, Map.of());
    }

    protected ResultActions answer(String email, String a1, String a2) throws Exception {
        return post("/milestones/" + quiz + "/completions", email,
                Map.of("answers", Map.of(String.valueOf(q1), a1, String.valueOf(q2), a2)));
    }

    protected ResultActions pause(String email) throws Exception {
        return post("/events/" + event + "/pause", email, Map.of());
    }

    protected ResultActions resume(String email, long registrationId, String code) throws Exception {
        return post("/marshal/events/" + event + "/resumes", email,
                Map.of("qrValue", qr(registrationId), "code", code, "durationMs", 4000));
    }

    protected String participation(long registrationId) {
        return jdbc.queryForList("select status from eventqr.participation_status where registration_id = ?",
                String.class, registrationId).stream().findFirst().orElse("NONE");
    }

    protected int progress(long registrationId) {
        return jdbc.queryForList("select progress_pct from eventqr.participation_status where registration_id = ?",
                Integer.class, registrationId).stream().findFirst().orElse(0);
    }

    protected int logCount(String type, String result) {
        return count("select count(*) from eventqr.pause_activity_log where entry_type = ? and result = ?", type, result);
    }

    private static Timestamp ts(Instant at) {
        return at == null ? null : Timestamp.from(at);
    }
}
