package com.eventqr.core.event;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Deletes an event with everything that hangs off it, children first so no foreign key is broken. */
@Component
class EventRemoval {
    private static final String IN_EVENT = "(select registration_id from eventqr.event_registration where event_id = ?)";
    private static final List<String> STEPS = List.of(
            "delete from eventqr.questionnaire_answer where response_id in (select r.response_id from eventqr.questionnaire_response r"
                    + " join eventqr.event_questionnaire q on q.questionnaire_id = r.questionnaire_id where q.event_id = ?)",
            "delete from eventqr.questionnaire_response where questionnaire_id in (select questionnaire_id from eventqr.event_questionnaire where event_id = ?)",
            "delete from eventqr.event_questionnaire where event_id = ?",
            "delete from eventqr.evaluation_metric_report where event_id = ?",
            "delete from eventqr.relay_test_account where event_id = ?",
            "delete from eventqr.manual_verification where sample_id in (select sample_id from eventqr.evaluation_sample where event_id = ?)",
            "delete from eventqr.evaluation_sample where event_id = ?",
            "delete from eventqr.baseline_record where event_id = ?",
            "delete from eventqr.event_secret_code where event_id = ?",
            "delete from eventqr.pause_activity_log where event_id = ?",
            "delete from eventqr.pause_record where registration_id in " + IN_EVENT,
            "delete from eventqr.certificate_decision where registration_id in " + IN_EVENT,
            "delete from eventqr.certificate_rule where event_id = ?",
            "delete from eventqr.certificate where registration_id in " + IN_EVENT,
            "delete from eventqr.milestone_completion where registration_id in " + IN_EVENT,
            "delete from eventqr.participation_status where registration_id in " + IN_EVENT,
            "delete from eventqr.marshal_assignment where event_id = ?",
            "delete from eventqr.milestone where event_id = ?",
            "delete from eventqr.event_milestone_setting where event_id = ?",
            "delete from eventqr.transaction_log where event_id = ?",
            "delete from eventqr.visit_transaction where registration_id in " + IN_EVENT,
            "delete from eventqr.attendance_transaction where registration_id in " + IN_EVENT,
            "delete from eventqr.entry_transaction where registration_id in " + IN_EVENT,
            "delete from eventqr.qr_credential where registration_id in " + IN_EVENT,
            "delete from eventqr.scan_purpose where event_id = ?",
            "delete from eventqr.staff_assignment where event_id = ?",
            "delete from eventqr.event_registration where event_id = ?",
            "delete from eventqr.event where event_id = ?");

    private final JdbcTemplate jdbc;

    EventRemoval(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void remove(Long eventId) {
        // Transaction-local: lets the append-only pause log be deleted together with its event, nothing else.
        jdbc.queryForObject("select set_config('eventqr.removing_event', 'on', true)", String.class);
        STEPS.forEach(sql -> jdbc.update(sql, eventId));
    }
}
