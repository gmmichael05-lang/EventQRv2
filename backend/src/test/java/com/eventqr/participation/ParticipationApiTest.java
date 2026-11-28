package com.eventqr.participation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.ExtensionTest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class ParticipationApiTest extends ExtensionTest {

    @BeforeEach
    void setUp() {
        runningEventWithMilestones();
    }

    ResultActions upload(String email, String name, byte[] bytes) throws Exception {
        var req = multipart("/milestones/" + submission + "/completions");
        if (bytes != null) {
            req.file(new MockMultipartFile("file", name, "application/octet-stream", bytes));
        }
        return mvc.perform(req.header("Authorization", "Bearer " + token(email)));
    }

    @Test
    void completionsAddTheirWeightOnce() throws Exception {
        complete("a@x.com", activity).andExpect(status().isCreated()).andExpect(jsonPath("$.progressPct").value(20));
        complete("a@x.com", activity).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_COMPLETED"));
        assertThat(progress(registration)).isEqualTo(20);
        assertThat(participation(registration)).isEqualTo("ACTIVE");
    }

    @Test
    void attendeesMustCheckInFirst() throws Exception {
        complete("b@x.com", activity).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CHECK_IN_FIRST"))
                .andExpect(jsonPath("$.message").value("Check in at the event first."));
        jdbc.update("insert into eventqr.attendance_transaction(registration_id, scanned_by, scanned_at) values (?,?,now())",
                registration2, staffUser);
        complete("b@x.com", activity).andExpect(status().isCreated());
    }

    @Test
    void quizIsScoredAgainstTheKeyAndTheKeyIsNeverSent() throws Exception {
        get("/milestones/" + quiz, "a@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(content().string(not(containsString("correctAnswer"))));
        post("/milestones/" + quiz + "/completions", "a@x.com", Map.of("answers", Map.of(String.valueOf(q1), "HTTPS")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UNANSWERED"));
        answer("a@x.com", "HTTPS", "Computer Personal Unit").andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(1)).andExpect(jsonPath("$.maxScore").value(2))
                .andExpect(jsonPath("$.progressPct").value(50));
    }

    @Test
    void answersOutsideTheChoicesAreWrongNotErrors() throws Exception {
        post("/milestones/" + quiz + "/completions", "a@x.com", Map.of("answers",
                Map.of(String.valueOf(q1), "<script>", String.valueOf(q2), "", "999999", "x")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.score").value(0));
    }

    @Test
    void submissionsAcceptDocumentsAndRefuseOtherFiles() throws Exception {
        upload("a@x.com", "notes.exe", "MZ-not-a-document".getBytes()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_TYPE"));
        upload("a@x.com", "fake.pdf", "MZ-renamed".getBytes()).andExpect(status().isBadRequest());
        upload("a@x.com", null, null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FILE_MISSING"));
        complete("a@x.com", submission).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FILE_MISSING"));
        upload("a@x.com", "reflection.pdf", "%PDF-1.7 reflection".getBytes()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.progressPct").value(30));
        assertThat(jdbc.queryForObject("select submission_ref from eventqr.milestone_completion", String.class))
                .doesNotContain("reflection").doesNotContain("/").doesNotContain("\\");
    }

    @Test
    void windowsAreEnforced() throws Exception {
        long later = milestone(event, "Later", "OTHER_ACTIVITY", 1, clock.instant().plus(Duration.ofMinutes(30)), null, false, null);
        long done = milestone(event, "Done", "OTHER_ACTIVITY", 1, null, clock.instant().minus(Duration.ofMinutes(1)), false, null);
        complete("a@x.com", later).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_OPEN"));
        complete("a@x.com", done).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLOSED"));
        clock.advance(HOUR.multipliedBy(2));
        complete("a@x.com", activity).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLOSED"));
    }

    @Test
    void myProgressListsEachMilestoneWithItsState() throws Exception {
        long later = milestone(event, "Later", "OTHER_ACTIVITY", 1, clock.instant().plus(Duration.ofMinutes(30)), null, false, null);
        complete("a@x.com", activity);
        get("/events/" + event + "/my-progress", "a@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.milestonesEnabled").value(true))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.progressPct").value(20))
                .andExpect(jsonPath("$.completedCount").value(1))
                .andExpect(jsonPath("$.milestones[0].state").value("COMPLETED"))
                .andExpect(jsonPath("$.milestones[1].state").value("OPEN"))
                .andExpect(jsonPath("$.milestones[?(@.milestoneId == " + later + ")].state").value("UPCOMING"));
        get("/events/" + event + "/my-progress", "b@x.com").andExpect(jsonPath("$.status").value("NOT_STARTED"))
                .andExpect(jsonPath("$.progressPct").value(0));
        get("/events/" + event + "/my-progress", "staff@x.com").andExpect(status().isForbidden());
    }

    @Test
    void organizerSeesEveryAttendeesProgress() throws Exception {
        complete("a@x.com", activity);
        get("/events/" + event + "/progress", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].attendeeName").value("Name of a@x.com"))
                .andExpect(jsonPath("$[0].progressPct").value(20))
                .andExpect(jsonPath("$[1].status").value("NOT_STARTED"));
        get("/events/" + event + "/progress?status=NOT_STARTED", "org@x.com").andExpect(jsonPath("$.length()").value(1));
        get("/events/" + event + "/progress?q=b%40x", "org@x.com").andExpect(jsonPath("$.length()").value(1));
        get("/events/" + event + "/progress", "org2@x.com").andExpect(status().isForbidden());
    }

    @Test
    void attendanceOnlyEventsHaveNoMilestones() throws Exception {
        milestoneSetting(event, false, "READY");
        get("/events/" + event + "/my-progress", "a@x.com").andExpect(jsonPath("$.milestonesEnabled").value(false));
        complete("a@x.com", activity).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ATTENDANCE_ONLY"))
                .andExpect(jsonPath("$.message").value("This event uses attendance only."));
        milestoneSetting(event, true, "DRAFT");
        complete("a@x.com", activity).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_READY"));
    }

    @Test
    void otherPeopleCannotCompleteForTheAttendee() throws Exception {
        complete("staff@x.com", activity).andExpect(status().isForbidden());
        long otherEvent = running(organizer);
        long foreign = milestone(otherEvent, "Elsewhere", "OTHER_ACTIVITY", 100, null, null, false, null);
        complete("a@x.com", foreign).andExpect(status().isForbidden());
        complete("a@x.com", 999999).andExpect(status().isNotFound());
    }

    @Test
    void aBoothScanCompletesALinkedActivity() throws Exception {
        long booth = purpose(event, "Sponsor booth", "VISIT");
        jdbc.update("update eventqr.milestone set linked_scan_purpose_id = ? where milestone_id = ?", booth, activity);
        complete("a@x.com", activity).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LINKED_SCAN_ONLY"));
        post("/events/" + event + "/scans", "staff@x.com", Map.of("qrValue", qr(registration), "scanPurposeId", booth))
                .andExpect(status().isCreated());
        assertThat(progress(registration)).isEqualTo(20);
        assertThat(jdbc.queryForObject("select source from eventqr.milestone_completion", String.class)).isEqualTo("LINKED_SCAN");
    }

    @Test
    void manyTapsAtOnceCompleteOnce() throws Exception {
        token("a@x.com");
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Callable<Integer> c = () -> {
                go.await();
                return complete("a@x.com", activity).andReturn().getResponse().getStatus();
            };
            results.add(pool.submit(c));
        }
        go.countDown();
        List<Integer> codes = new ArrayList<>();
        for (Future<Integer> f : results) {
            codes.add(f.get());
        }
        pool.shutdown();
        assertThat(codes).containsOnlyOnce(201).containsOnly(201, 409);
        assertThat(progress(registration)).isEqualTo(20);
    }
}
