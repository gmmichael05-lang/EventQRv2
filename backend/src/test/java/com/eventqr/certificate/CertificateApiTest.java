package com.eventqr.certificate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.ExtensionTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

class CertificateApiTest extends ExtensionTest {
    @MockitoSpyBean
    ExistingCertificateGenerationClient generation;

    long c, d, e, f;

    @BeforeEach
    void setUp() {
        runningEventWithMilestones();
        doCallRealMethod().when(generation).send(anyLong(), anyLong(), any());
    }

    /** Four attended. a: 100% and 2/2; b: 70% and 1/2; c: 20%, paused and never resumed; d: none. e did not attend. */
    void sixAttendees() throws Exception {
        c = registration(user("c@x.com", "ATTENDEE"), event);
        d = registration(user("d@x.com", "ATTENDEE"), event);
        e = registration(user("e@x.com", "ATTENDEE"), event);
        jdbc.update("insert into eventqr.attendance_transaction(registration_id, scanned_by, scanned_at) values (?,?,now())",
                registration2, staffUser);
        entered(c, staffUser);
        entered(d, staffUser);
        complete("a@x.com", activity);
        answer("a@x.com", "HTTPS", "Central Processing Unit");
        jdbc.update("insert into eventqr.milestone_completion(milestone_id, registration_id, completed_at, submission_ref, "
                + "source, counted) values (?,?,now(),'x','IN_APP',true)", submission, registration);
        jdbc.update("update eventqr.participation_status set progress_pct = 100 where registration_id = ?", registration);
        complete("b@x.com", activity);
        answer("b@x.com", "HTTPS", "Computer Personal Unit");
        complete("c@x.com", activity);
        pause("c@x.com");
    }

    Map<String, Object> rules(Integer threshold, Integer quizMin) {
        Map<String, Object> m = new HashMap<>();
        m.put("participationThresholdPct", threshold);
        m.put("excellenceRequiresCompletion", true);
        m.put("minScores", List.of(new HashMap<>(Map.of("milestoneId", quiz, "minScorePct", quizMin == null ? "" : quizMin))));
        return m;
    }

    @Test
    void rulesAreValidatedAndOnlyEditableBeforeTheStart() throws Exception {
        long upcomingEvent = upcoming(organizer);
        milestoneSetting(upcomingEvent, true, "DRAFT");
        long graded = milestone(upcomingEvent, "Quiz", "QUIZ", 50, null, null, true, 4);
        long plain = milestone(upcomingEvent, "Talk", "OTHER_ACTIVITY", 50, null, null, false, null);
        String url = "/events/" + upcomingEvent + "/certificate-rules";
        put(url, "org@x.com", Map.of("participationThresholdPct", 100, "minScores", List.of())).andExpect(status().isBadRequest());
        put(url, "org@x.com", Map.of("minScores", List.of(Map.of("milestoneId", plain, "minScorePct", 50))))
                .andExpect(status().isBadRequest());
        put(url, "org@x.com", Map.of("minScores", List.of(Map.of("milestoneId", graded, "minScorePct", 101))))
                .andExpect(status().isBadRequest());
        put(url, "org@x.com", Map.of("participationThresholdPct", 40,
                "minScores", List.of(Map.of("milestoneId", graded, "minScorePct", 80)))).andExpect(status().isOk())
                .andExpect(jsonPath("$.participationThresholdPct").value(40))
                .andExpect(jsonPath("$.gradedMilestones[0].minScorePct").value(80));
        // Acing the graded milestones alone earns Excellence unless the organizer asks for full completion too.
        get(url, "org@x.com").andExpect(jsonPath("$.excellenceRequiresCompletion").value(false));
        put("/events/" + event + "/certificate-rules", "org@x.com", Map.of("minScores", List.of()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EVENT_STARTED"));
        get(url, "a@x.com").andExpect(status().isForbidden());
    }

    @Test
    void previewAssignsTheHighestTypeEachAttendeeQualifiesFor() throws Exception {
        sixAttendees();
        minScore(quiz, 80);
        threshold(event, 40);
        get("/events/" + event + "/certificate-decisions/preview", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.attendees.length()").value(4))
                .andExpect(jsonPath("$.counts.EXCELLENCE").value(1))
                .andExpect(jsonPath("$.counts.PARTICIPATION").value(1))
                .andExpect(jsonPath("$.counts.ATTENDANCE").value(2))
                .andExpect(jsonPath("$.attendees[?(@.registrationId == " + registration + ")].certificateType").value("EXCELLENCE"))
                .andExpect(jsonPath("$.attendees[?(@.registrationId == " + registration2 + ")].certificateType").value("PARTICIPATION"))
                .andExpect(jsonPath("$.attendees[?(@.registrationId == " + c + ")].certificateType").value("ATTENDANCE"))
                .andExpect(jsonPath("$.attendees[?(@.registrationId == " + c + ")].pausedNotResumed").value(true))
                .andExpect(jsonPath("$.eventEnded").value(false));
        threshold(event, null);
        get("/events/" + event + "/certificate-decisions/preview", "org@x.com")
                .andExpect(jsonPath("$.attendees[?(@.registrationId == " + c + ")].certificateType").value("PARTICIPATION"));
    }

    @Test
    void finalizeSendsEachTypeOnceAfterTheEvent() throws Exception {
        sixAttendees();
        post("/events/" + event + "/certificate-decisions/finalize", "org@x.com", Map.of())
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EVENT_NOT_ENDED"));
        clock.advance(HOUR.multipliedBy(2));
        post("/events/" + event + "/certificate-decisions/finalize", "org@x.com", Map.of())
                .andExpect(status().isOk()).andExpect(jsonPath("$.sent").value(4)).andExpect(jsonPath("$.failed").value(0));
        post("/events/" + event + "/certificate-decisions/finalize", "org@x.com", Map.of())
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_FINALIZED"));
        get("/registrations/" + registration + "/certificate", "a@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateType").value("COMPLETION"));
        get("/registrations/" + e + "/certificate", "e@x.com").andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select status from eventqr.pause_record", String.class)).isEqualTo("NOT_RESUMED");
        get("/events/" + event + "/certificate-decisions/preview", "org@x.com")
                .andExpect(jsonPath("$.finalized").value(true))
                .andExpect(jsonPath("$.attendees[0].sendStatus").value("SENT"));
    }

    @Test
    void aFailedSendKeepsTheDecisionAndCanBeRetried() throws Exception {
        sixAttendees();
        clock.advance(HOUR.multipliedBy(2));
        doReturn(CertificateGenerationAdapter.SendResult.failed("Certificate service unavailable"))
                .when(generation).send(anyLong(), anyLong(), any());
        post("/events/" + event + "/certificate-decisions/finalize", "org@x.com", Map.of())
                .andExpect(jsonPath("$.failed").value(4));
        assertThat(count("select count(*) from eventqr.certificate_decision where send_status = 'FAILED'")).isEqualTo(4);
        doCallRealMethod().when(generation).send(anyLong(), anyLong(), any());
        post("/events/" + event + "/certificate-decisions/retry", "org@x.com", Map.of())
                .andExpect(jsonPath("$.sent").value(4)).andExpect(jsonPath("$.failed").value(0));
        // Certificates are cumulative: each attendee holds every type up to the decided one.
        assertThat(count("select count(*) from eventqr.certificate")).isEqualTo(8);
        get("/registrations/" + registration + "/certificates", "a@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].certificateType").value("COMPLETION"))
                .andExpect(jsonPath("$[1].certificateType").value("PARTICIPATION"))
                .andExpect(jsonPath("$[2].certificateType").value("ATTENDANCE"));
    }

    @Test
    void organizerRemovesAnEventWithAllItsData() throws Exception {
        sixAttendees();
        clock.advance(HOUR.multipliedBy(2));
        post("/events/" + event + "/certificate-decisions/finalize", "org@x.com", Map.of()).andExpect(status().isOk());
        delete("/events/" + event, "a@x.com").andExpect(status().isForbidden());
        delete("/events/" + event, "org@x.com").andExpect(status().isNoContent());
        assertThat(count("select count(*) from eventqr.event where event_id = " + event)).isZero();
        assertThat(count("select count(*) from eventqr.certificate")).isZero();
        assertThat(count("select count(*) from eventqr.event_registration")).isZero();
        get("/events/" + event, "org@x.com").andExpect(status().isNotFound());
    }

    @Test
    void eventsWithoutMilestonesKeepTheOldCertificate() throws Exception {
        milestoneSetting(event, false, "READY");
        clock.advance(HOUR.multipliedBy(2));
        post("/events/" + event + "/certificate-decisions/finalize", "org@x.com", Map.of())
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("MILESTONES_DISABLED"));
        get("/registrations/" + registration + "/certificate", "a@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateType").value("ATTENDANCE"));
    }
}
