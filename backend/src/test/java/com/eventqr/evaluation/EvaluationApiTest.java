package com.eventqr.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.ExtensionTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EvaluationApiTest extends ExtensionTest {

    @BeforeEach
    void setUp() {
        runningEventWithMilestones();
    }

    String url(String path) {
        return "/events/" + event + "/evaluation/" + path;
    }

    @Test
    void baselineIsSavedAndValidated() throws Exception {
        get(url("baseline"), "org@x.com").andExpect(status().isNoContent());
        put(url("baseline"), "org@x.com", Map.of("verificationMethod", "", "certificateBasis", "x", "timeSpentMin", 5))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.verificationMethod").exists());
        put(url("baseline"), "org@x.com", Map.of("verificationMethod", "Paper checklist", "certificateBasis", "Attendance only",
                "timeSpentMin", 90, "notes", "Interview 1")).andExpect(status().isOk());
        put(url("baseline"), "org@x.com", Map.of("verificationMethod", "Sign-in sheet", "certificateBasis", "Attendance only",
                "timeSpentMin", 60)).andExpect(status().isOk());
        get(url("baseline"), "org@x.com").andExpect(jsonPath("$.verificationMethod").value("Sign-in sheet"));
        put(url("baseline"), "org2@x.com", Map.of("verificationMethod", "x", "certificateBasis", "x", "timeSpentMin", 1))
                .andExpect(status().isForbidden());
    }

    @Test
    void sampleIsDrawnOnceAfterTheEventWithoutSystemValues() throws Exception {
        post(url("samples"), "org@x.com", Map.of("size", 5)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_ENDED"));
        clock.advance(HOUR.multipliedBy(2));
        post(url("samples"), "org@x.com", Map.of("size", 0)).andExpect(status().isBadRequest());
        post(url("samples"), "org@x.com", Map.of("size", 5)).andExpect(status().isOk())
                .andExpect(jsonPath("$.attendedCount").value(1))
                .andExpect(jsonPath("$.samples.length()").value(1))
                .andExpect(jsonPath("$.samples[0].progressPct").doesNotExist());
        post(url("samples"), "org@x.com", Map.of("size", 5)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_DRAWN"));
    }

    @Test
    void metricsCompareTheSystemWithTheManualCheck() throws Exception {
        long c = registration(user("c@x.com", "ATTENDEE"), event);
        entered(c, staffUser);
        complete("a@x.com", activity);
        jdbc.update("insert into eventqr.relay_test_account(event_id, registration_id, marked_by, marked_at) values (?,?,?,now())",
                event, c, organizer);
        pause("c@x.com");
        complete("c@x.com", activity);
        resume("c@x.com", c, CODE);
        resume("marshal@x.com", c, "Wrong999");
        resume("marshal@x.com", c, CODE);
        clock.advance(HOUR.multipliedBy(2));
        var samples = read(post(url("samples"), "org@x.com", Map.of("size", 10)));
        for (var s : samples.get("samples")) {
            boolean isA = s.get("registrationId").asLong() == registration;
            put(url("samples/" + s.get("sampleId").asLong() + "/manual"), "org@x.com",
                    Map.of("manualProgressPct", isA ? 20 : 10, "expectedCertificateType", "PARTICIPATION"))
                    .andExpect(status().isOk());
        }
        put(url("samples/" + samples.get("samples").get(0).get("sampleId").asLong() + "/manual"), "org@x.com",
                Map.of("manualProgressPct", 101, "expectedCertificateType", "PARTICIPATION")).andExpect(status().isBadRequest());
        get(url("metrics"), "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.progressAccuracy.numerator").value(1))
                .andExpect(jsonPath("$.progressAccuracy.denominator").value(2))
                .andExpect(jsonPath("$.progressAccuracy.met").value(false))
                .andExpect(jsonPath("$.certificateAgreement.numerator").value(1))
                .andExpect(jsonPath("$.relayPrevention.numerator").value(3))
                .andExpect(jsonPath("$.relayPrevention.denominator").value(3))
                .andExpect(jsonPath("$.relayPrevention.met").value(true))
                .andExpect(jsonPath("$.avgResumeMs").value(4000));
        assertThat(count("select count(*) from eventqr.evaluation_metric_report")).isEqualTo(1);
        String csv = get(url("metrics/export?format=csv"), "org@x.com").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(csv).contains("Progress accuracy").contains("Relay prevention");
    }

    @Test
    void relayTestAccountsAreMarkedByTheOrganizer() throws Exception {
        put(url("relay-test-accounts"), "org@x.com", Map.of("registrationIds", List.of(registration2)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        put(url("relay-test-accounts"), "org@x.com", Map.of("registrationIds", List.of(999999)))
                .andExpect(status().isBadRequest());
        put(url("relay-test-accounts"), "org@x.com", Map.of("registrationIds", List.of()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void questionnaireCollectsOneConsentedResponsePerParticipant() throws Exception {
        String q = "/events/" + event + "/questionnaire";
        post(q + "/open", "org@x.com", Map.of()).andExpect(status().isConflict());
        clock.advance(HOUR.multipliedBy(2));
        get(q, "a@x.com").andExpect(jsonPath("$.status").value("NOT_OPEN"));
        post(q + "/open", "org@x.com", Map.of()).andExpect(status().isOk());
        var items = read(get(q, "a@x.com").andExpect(jsonPath("$.items.length()").value(6))
                .andExpect(jsonPath("$.userGroup").value("ATTENDEE")));
        Map<String, Object> ratings = new HashMap<>();
        items.get("items").forEach(i -> ratings.put(i.get("itemId").asText(), 4));
        post(q + "/responses", "a@x.com", Map.of("consent", false, "ratings", ratings)).andExpect(status().isBadRequest());
        Map<String, Object> missing = new HashMap<>(ratings);
        missing.remove(missing.keySet().iterator().next());
        post(q + "/responses", "a@x.com", Map.of("consent", true, "ratings", missing)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNANSWERED"));
        post(q + "/responses", "a@x.com", Map.of("consent", true, "ratings", ratings)).andExpect(status().isCreated());
        post(q + "/responses", "a@x.com", Map.of("consent", true, "ratings", ratings)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You have already answered this questionnaire."));
        Map<String, Object> fives = new HashMap<>();
        ratings.keySet().forEach(k -> fives.put(k, 5));
        post(q + "/responses", "marshal@x.com", Map.of("consent", true, "ratings", fives)).andExpect(status().isCreated());
        post(q + "/responses", "b@x.com", Map.of("consent", true, "ratings", fives)).andExpect(status().isForbidden());
        post(q + "/responses", "staff@x.com", Map.of("consent", true, "ratings", fives)).andExpect(status().isForbidden());
        get(q + "/results", "org@x.com").andExpect(jsonPath("$.responses").value(2))
                .andExpect(jsonPath("$.overall.usefulness").value(4.5))
                .andExpect(jsonPath("$.overall.met").value(true))
                .andExpect(jsonPath("$.groups.MARSHAL.responses").value(1));
    }
}
