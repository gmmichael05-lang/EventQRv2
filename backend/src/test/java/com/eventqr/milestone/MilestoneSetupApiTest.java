package com.eventqr.milestone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.ExtensionTest;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MilestoneSetupApiTest extends ExtensionTest {
    long upcomingEvent;

    @BeforeEach
    void setUp() {
        runningEventWithMilestones();
        upcomingEvent = upcoming(organizer);
    }

    Map<String, Object> form(String name, String type, int weight) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("milestoneType", type);
        m.put("weightPct", weight);
        return m;
    }

    Map<String, Object> quizForm(int weight) {
        Map<String, Object> m = form("Quiz", "QUIZ", weight);
        m.put("graded", true);
        m.put("questions", List.of(
                Map.of("questionText", "2 + 2?", "choices", List.of("3", "4"), "correctAnswer", "4", "points", 2),
                Map.of("questionText", "Capital of PH?", "choices", List.of("Cebu", "Manila"), "correctAnswer", "Manila",
                        "points", 1)));
        return m;
    }

    String url() {
        return "/events/" + upcomingEvent + "/milestones";
    }

    @Test
    void organizerTurnsMilestonesOnAndOff() throws Exception {
        get("/events/" + upcomingEvent + "/milestone-settings", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.milestonesEnabled").value(false));
        put("/events/" + upcomingEvent + "/milestone-settings", "org@x.com", Map.of("enabled", true))
                .andExpect(status().isOk()).andExpect(jsonPath("$.milestonesEnabled").value(true))
                .andExpect(jsonPath("$.setStatus").value("DRAFT"));
        put("/events/" + upcomingEvent + "/milestone-settings", "org@x.com", Map.of("enabled", false))
                .andExpect(jsonPath("$.milestonesEnabled").value(false));
        put("/events/" + upcomingEvent + "/milestone-settings", "org2@x.com", Map.of("enabled", true))
                .andExpect(status().isForbidden());
        put("/events/" + upcomingEvent + "/milestone-settings", "a@x.com", Map.of("enabled", true))
                .andExpect(status().isForbidden());
    }

    @Test
    void cannotTurnOffAfterACompletionOrOnAfterTheStart() throws Exception {
        complete("a@x.com", activity).andExpect(status().isCreated());
        put("/events/" + event + "/milestone-settings", "org@x.com", Map.of("enabled", false))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("MILESTONES_LOCKED"))
                .andExpect(jsonPath("$.message").value("Milestones cannot be turned off after attendees have completed them."));
        long started = running(organizer);
        put("/events/" + started + "/milestone-settings", "org@x.com", Map.of("enabled", true))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EVENT_STARTED"));
    }

    @Test
    void weightsMustTotalExactly100() throws Exception {
        milestoneSetting(upcomingEvent, true, "DRAFT");
        post(url(), "org@x.com", form("Keynote", "OTHER_ACTIVITY", 20)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalWeight").value(20)).andExpect(jsonPath("$.setStatus").value("DRAFT"));
        post(url(), "org@x.com", form("Reflection", "SUBMISSION", 90)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WEIGHT_OVER_100"))
                .andExpect(jsonPath("$.message", containsString("80%")));
        post(url(), "org@x.com", quizForm(50)).andExpect(status().isCreated());
        long last = read(post(url(), "org@x.com", form("Reflection", "SUBMISSION", 30)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalWeight").value(100)).andExpect(jsonPath("$.setStatus").value("READY")))
                .get("milestone").get("milestoneId").asLong();
        put(url() + "/" + last, "org@x.com", form("Reflection", "SUBMISSION", 31)).andExpect(status().isUnprocessableEntity());
        put(url() + "/" + last, "org@x.com", form("Reflection", "SUBMISSION", 20)).andExpect(status().isOk())
                .andExpect(jsonPath("$.setStatus").value("DRAFT"));
        delete(url() + "/" + last, "org@x.com").andExpect(status().isNoContent());
        get(url(), "org@x.com").andExpect(jsonPath("$.milestones.length()").value(2))
                .andExpect(jsonPath("$.totalWeight").value(70));
    }

    @Test
    void fieldsAndWindowsAreValidated() throws Exception {
        milestoneSetting(upcomingEvent, true, "DRAFT");
        post(url(), "org@x.com", form("", "OTHER_ACTIVITY", 0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists()).andExpect(jsonPath("$.fieldErrors.weightPct").exists());
        post(url(), "org@x.com", form("X", "OTHER_ACTIVITY", 101)).andExpect(status().isBadRequest());
        Map<String, Object> outside = form("X", "OTHER_ACTIVITY", 10);
        outside.put("openAt", clock.instant().toString());
        outside.put("closeAt", clock.instant().plus(HOUR.multipliedBy(5)).toString());
        post(url(), "org@x.com", outside).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid milestone time window."));
        Map<String, Object> badQuiz = quizForm(10);
        badQuiz.put("questions", List.of(Map.of("questionText", "Q", "choices", List.of("a", "b"), "correctAnswer", "c",
                "points", 1)));
        post(url(), "org@x.com", badQuiz).andExpect(status().isBadRequest());
        Map<String, Object> emptyQuiz = quizForm(10);
        emptyQuiz.put("questions", List.of());
        post(url(), "org@x.com", emptyQuiz).andExpect(status().isBadRequest());
        Map<String, Object> gradedActivity = form("X", "OTHER_ACTIVITY", 10);
        gradedActivity.put("graded", true);
        post(url(), "org@x.com", gradedActivity).andExpect(status().isBadRequest());
    }

    @Test
    void quizKeepsItsQuestionsAndMaximumScore() throws Exception {
        milestoneSetting(upcomingEvent, true, "DRAFT");
        post(url(), "org@x.com", quizForm(40)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.milestone.maxScore").value(3))
                .andExpect(jsonPath("$.milestone.questions.length()").value(2))
                .andExpect(jsonPath("$.milestone.questions[0].correctAnswer").value("4"));
    }

    @Test
    void milestonesAreReadOnlyOnceTheEventStartsAndNeedTheSettingOn() throws Exception {
        post("/events/" + event + "/milestones", "org@x.com", form("Late", "OTHER_ACTIVITY", 5))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EVENT_STARTED"));
        delete("/events/" + event + "/milestones/" + activity, "org@x.com").andExpect(status().isConflict());
        post(url(), "org@x.com", form("X", "OTHER_ACTIVITY", 5)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MILESTONES_DISABLED"));
        milestoneSetting(upcomingEvent, true, "DRAFT");
        post(url(), "org2@x.com", form("X", "OTHER_ACTIVITY", 5)).andExpect(status().isForbidden());
    }

    @Test
    void linkedActivityNeedsABoothOfThisEvent() throws Exception {
        milestoneSetting(upcomingEvent, true, "DRAFT");
        Map<String, Object> linked = form("Booths", "OTHER_ACTIVITY", 30);
        linked.put("linkedScanPurposeId", purposeId(upcomingEvent, "ENTRY"));
        post(url(), "org@x.com", linked).andExpect(status().isBadRequest());
        linked.put("linkedScanPurposeId", purpose(upcomingEvent, "Sponsor booth", "VISIT"));
        post(url(), "org@x.com", linked).andExpect(status().isCreated())
                .andExpect(jsonPath("$.milestone.linkedScanPurposeId").exists());
    }

    @Test
    void scheduleCannotMoveAwayFromMilestoneWindows() throws Exception {
        milestoneSetting(upcomingEvent, true, "DRAFT");
        Map<String, Object> windowed = form("Talk", "OTHER_ACTIVITY", 10);
        windowed.put("openAt", clock.instant().plus(HOUR.multipliedBy(1)).plus(Duration.ofMinutes(10)).toString());
        windowed.put("closeAt", clock.instant().plus(HOUR.multipliedBy(1)).plus(Duration.ofMinutes(40)).toString());
        post(url(), "org@x.com", windowed).andExpect(status().isCreated());
        put("/events/" + upcomingEvent, "org@x.com", Map.of("eventName", "E", "venue", "V",
                "startsAt", clock.instant().plus(HOUR.multipliedBy(3)).toString(),
                "endsAt", clock.instant().plus(HOUR.multipliedBy(4)).toString()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SCHEDULE_CONFLICT"));
    }

    @Test
    void marshalsAreChosenFromStaff() throws Exception {
        long other = staff(event, user("lea@x.com", "STAFF"));
        get("/events/" + event + "/marshals", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        long id = read(post("/events/" + event + "/marshals", "org@x.com", Map.of("staffAssignmentId", other))
                .andExpect(status().isCreated())).get("marshalAssignmentId").asLong();
        post("/events/" + event + "/marshals", "org@x.com", Map.of("staffAssignmentId", other))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_MARSHAL"));
        post("/events/" + event + "/marshals", "org@x.com", Map.of("staffAssignmentId", 999999))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Assign this user as staff first."));
        post("/events/" + event + "/marshals", "org2@x.com", Map.of("staffAssignmentId", other))
                .andExpect(status().isForbidden());
        delete("/events/" + event + "/marshals/" + id, "org@x.com").andExpect(status().isNoContent());
        assertThat(count("select count(*) from eventqr.marshal_assignment where status = 'ACTIVE'")).isEqualTo(1);
        get("/marshal/events", "marshal@x.com").andExpect(jsonPath("$[0].eventId").value(event));
        get("/marshal/events", "staff@x.com").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void removingTheStaffAssignmentEndsTheMarshalRole() throws Exception {
        delete("/events/" + event + "/staff/" + marshalStaffAssignment, "org@x.com").andExpect(status().isNoContent());
        assertThat(count("select count(*) from eventqr.marshal_assignment where status = 'ACTIVE'")).isZero();
        post("/marshal/events/" + event + "/lookup", "marshal@x.com", Map.of("qrValue", qr(registration)))
                .andExpect(status().isForbidden());
    }
}
