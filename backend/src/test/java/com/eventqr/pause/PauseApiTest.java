package com.eventqr.pause;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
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

/** Includes the scripted relay scenarios of the proposal. */
class PauseApiTest extends ExtensionTest {

    @BeforeEach
    void setUp() {
        runningEventWithMilestones();
    }

    Map<String, Object> scan(long registrationId) {
        return Map.of("qrValue", qr(registrationId), "durationMs", 3000);
    }

    @Test
    void pauseLocksMilestonesAndFreezesProgress() throws Exception {
        complete("a@x.com", activity);
        pause("a@x.com").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PAUSED"))
                .andExpect(jsonPath("$.progressPct").value(20));
        pause("a@x.com").andExpect(status().isOk());
        complete("a@x.com", submission).andExpect(status().isLocked()).andExpect(jsonPath("$.code").value("MILESTONES_LOCKED"))
                .andExpect(jsonPath("$.message").value("Milestones are locked while paused. See a marshal to resume."));
        get("/milestones/" + quiz, "a@x.com").andExpect(status().isLocked());
        answer("a@x.com", "HTTPS", "Central Processing Unit").andExpect(status().isLocked());
        assertThat(progress(registration)).isEqualTo(20);
        assertThat(logCount("LOCKED_ATTEMPT", "FLAGGED")).isEqualTo(3);
        assertThat(logCount("PAUSE", "ACCEPTED")).isEqualTo(1);
        get("/events/" + event + "/my-progress", "a@x.com").andExpect(jsonPath("$.status").value("PAUSED"))
                .andExpect(jsonPath("$.milestones[1].state").value("LOCKED"))
                .andExpect(jsonPath("$.milestones[0].state").value("COMPLETED"));
    }

    @Test
    void onlyCheckedInAttendeesCanPause() throws Exception {
        pause("b@x.com").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_CHECKED_IN"))
                .andExpect(jsonPath("$.message").value("You have not checked in to this event."));
        pause("staff@x.com").andExpect(status().isForbidden());
        clock.advance(HOUR.multipliedBy(2));
        pause("a@x.com").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EVENT_ENDED"));
    }

    @Test
    void marshalChecksThePauseAtTheExit() throws Exception {
        pause("a@x.com");
        post("/marshal/events/" + event + "/lookup", "marshal@x.com", Map.of("qrValue", qr(registration)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAUSED"))
                .andExpect(jsonPath("$.attendeeName").value("Name of a@x.com"))
                .andExpect(jsonPath("$.pause.checkStatus").value("PENDING"));
        post("/marshal/events/" + event + "/pause-checks", "marshal@x.com", scan(registration)).andExpect(status().isOk());
        post("/marshal/events/" + event + "/pause-checks", "marshal@x.com", scan(registration))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_CHECKED"));
        assertThat(jdbc.queryForObject("select action_duration_ms from eventqr.pause_activity_log where entry_type = 'PAUSE_CHECKED'",
                Long.class)).isEqualTo(3000);
        post("/marshal/events/" + event + "/pause-checks", "marshal@x.com", scan(registration2))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_PAUSED"));
    }

    @Test
    void theRightCodeResumesAndTheWrongOneIsLogged() throws Exception {
        pause("a@x.com");
        clock.advance(Duration.ofMinutes(10));
        resume("marshal@x.com", registration, "Wrong999").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("WRONG_CODE")).andExpect(jsonPath("$.message", containsString("1 of 5")));
        assertThat(participation(registration)).isEqualTo("PAUSED");
        resume("marshal@x.com", registration, CODE).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.pausedDurationSec").value(600));
        complete("a@x.com", activity).andExpect(status().isCreated());
        assertThat(logCount("WRONG_CODE", "REJECTED")).isEqualTo(1);
        assertThat(logCount("RESUME", "ACCEPTED")).isEqualTo(1);
        assertThat(count("select count(*) from eventqr.transaction_log where transaction_type in ('PAUSE','RESUME')")).isEqualTo(2);
    }

    @Test
    void fiveWrongCodesBlockThatMarshalForFiveMinutes() throws Exception {
        pause("a@x.com");
        for (int i = 1; i <= 4; i++) {
            resume("marshal@x.com", registration, "Wrong999").andExpect(jsonPath("$.code").value("WRONG_CODE"));
        }
        resume("marshal@x.com", registration, "Wrong999").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("5 of 5")));
        assertThat(logCount("WRONG_CODE", "FLAGGED")).isEqualTo(1);
        resume("marshal@x.com", registration, CODE).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("RESUME_BLOCKED"));
        clock.advance(Duration.ofMinutes(6));
        resume("marshal@x.com", registration, "Wrong999").andExpect(jsonPath("$.message", containsString("1 of 5")));
        resume("marshal@x.com", registration, CODE).andExpect(status().isOk());
    }

    @Test
    void oneMarshalsBlockDoesNotStopAnother() throws Exception {
        long other = staff(event, user("lea@x.com", "STAFF"));
        marshal(other, event);
        pause("a@x.com");
        for (int i = 0; i < 5; i++) {
            resume("marshal@x.com", registration, "Wrong999");
        }
        resume("lea@x.com", registration, CODE).andExpect(status().isOk());
    }

    @Test
    void concurrentWrongCodesAreCountedExactly() throws Exception {
        pause("a@x.com");
        token("marshal@x.com");
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Callable<String> c = () -> {
                go.await();
                return read(resume("marshal@x.com", registration, "Wrong999")).get("code").asText();
            };
            results.add(pool.submit(c));
        }
        go.countDown();
        List<String> codes = new ArrayList<>();
        for (Future<String> f : results) {
            codes.add(f.get());
        }
        pool.shutdown();
        assertThat(codes.stream().filter("WRONG_CODE"::equals)).hasSize(5);
        assertThat(codes.stream().filter("RESUME_BLOCKED"::equals)).hasSize(3);
    }

    @Test
    void noOneElseCanResume() throws Exception {
        pause("a@x.com");
        resume("a@x.com", registration, CODE).andExpect(status().isForbidden());
        assertThat(logCount("UNAUTHORIZED_RESUME", "FLAGGED")).isEqualTo(1);
        resume("staff@x.com", registration, CODE).andExpect(status().isForbidden());
        resume("org@x.com", registration, CODE).andExpect(status().isForbidden());
        assertThat(logCount("UNAUTHORIZED_RESUME", "REJECTED")).isEqualTo(2);
        assertThat(participation(registration)).isEqualTo("PAUSED");
    }

    @Test
    void invalidCodesAndActiveAttendeesAreDeniedAndLogged() throws Exception {
        post("/marshal/events/" + event + "/lookup", "marshal@x.com", Map.of("qrValue", "garbage"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("INVALID_QR"));
        resume("marshal@x.com", registration, CODE).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_PAUSED"));
        assertThat(logCount("UNAUTHORIZED_RESUME", "REJECTED")).isEqualTo(2);
    }

    @Test
    void exitWithoutPauseIsLogged() throws Exception {
        post("/marshal/events/" + event + "/lookup", "marshal@x.com", Map.of("qrValue", qr(registration)))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        post("/marshal/events/" + event + "/exit-without-pause", "marshal@x.com", scan(registration))
                .andExpect(status().isCreated());
        assertThat(logCount("EXIT_WITHOUT_PAUSE", "ACCEPTED")).isEqualTo(1);
        pause("a@x.com");
        post("/marshal/events/" + event + "/exit-without-pause", "marshal@x.com", scan(registration))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_PAUSED"));
        get("/marshal/events/" + event + "/recent", "marshal@x.com").andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].entryType").value("EXIT_WITHOUT_PAUSE"));
    }

    @Test
    void organizerSetsTheCodeAndTheOldOneStopsAtOnce() throws Exception {
        get("/events/" + event + "/secret-code/status", "org@x.com").andExpect(jsonPath("$.codeSet").value(true));
        put("/events/" + event + "/secret-code", "org@x.com", Map.of("code", "abc", "confirm", "abc"))
                .andExpect(status().isBadRequest());
        put("/events/" + event + "/secret-code", "org@x.com", Map.of("code", "Gate-2026", "confirm", "Gate-2026"))
                .andExpect(status().isBadRequest());
        put("/events/" + event + "/secret-code", "org@x.com", Map.of("code", "Gate2026", "confirm", "Gate2027"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.confirm").exists());
        put("/events/" + event + "/secret-code", "org@x.com", Map.of("code", CODE, "confirm", CODE))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SAME_CODE"));
        put("/events/" + event + "/secret-code", "org@x.com", Map.of("code", "Gate2026", "confirm", "Gate2026"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("Gate2026"));
        String generated = read(post("/events/" + event + "/secret-code/generate", "org@x.com", Map.of())
                .andExpect(status().isOk())).get("code").asText();
        assertThat(generated).matches("[A-HJ-NP-Z2-9]{6}");
        put("/events/" + event + "/secret-code", "marshal@x.com", Map.of("code", "Gate2028", "confirm", "Gate2028"))
                .andExpect(status().isForbidden());
        assertThat(count("select count(*) from eventqr.event_secret_code where is_active")).isEqualTo(1);
        assertThat(count("select count(*) from eventqr.event_secret_code where code_hash like '%Gate2026%'")).isZero();
        // Forgotten code: the organizer and the event's marshals can read the current one; attendees cannot.
        get("/events/" + event + "/secret-code/status", "org@x.com").andExpect(jsonPath("$.code").value(generated));
        get("/events/" + event + "/secret-code/current", "marshal@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(generated));
        get("/events/" + event + "/secret-code/current", "a@x.com").andExpect(status().isForbidden());
        assertThat(logCount("CODE_CHANGED", "ACCEPTED")).isEqualTo(2);
        pause("a@x.com");
        resume("marshal@x.com", registration, "Gate2026").andExpect(jsonPath("$.code").value("WRONG_CODE"));
        resume("marshal@x.com", registration, generated).andExpect(status().isOk());
    }

    @Test
    void theLogCannotBeChanged() throws Exception {
        pause("a@x.com");
        assertThatThrownBy(() -> jdbc.update("update eventqr.pause_activity_log set result = 'ACCEPTED'"))
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.update("delete from eventqr.pause_activity_log")).hasMessageContaining("append-only");
    }

    @Test
    void aBoothScanWhilePausedIsFlaggedAndCountsNothing() throws Exception {
        long booth = purpose(event, "Sponsor booth", "VISIT");
        jdbc.update("update eventqr.milestone set linked_scan_purpose_id = ? where milestone_id = ?", booth, activity);
        pause("a@x.com");
        post("/events/" + event + "/scans", "staff@x.com", Map.of("qrValue", qr(registration), "scanPurposeId", booth))
                .andExpect(status().isCreated());
        assertThat(count("select count(*) from eventqr.milestone_completion")).isZero();
        assertThat(logCount("LOCKED_ATTEMPT", "FLAGGED")).isEqualTo(1);
    }

    @Test
    void pauseHistoryShowsEntriesAndTotals() throws Exception {
        pause("a@x.com");
        complete("a@x.com", activity);
        clock.advance(Duration.ofMinutes(28));
        resume("marshal@x.com", registration, "Wrong999");
        resume("marshal@x.com", registration, CODE);
        get("/events/" + event + "/pause-history", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].entryType").value("RESUME"))
                .andExpect(jsonPath("$.entries.length()").value(4))
                .andExpect(jsonPath("$.totals[0].totalPausedSec").value(1680))
                .andExpect(jsonPath("$.totals[0].flaggedAttempts").value(1));
        get("/events/" + event + "/pause-history?result=FLAGGED", "org@x.com").andExpect(jsonPath("$.entries.length()").value(1));
        get("/events/" + event + "/pause-history?type=WRONG_CODE", "org@x.com").andExpect(jsonPath("$.entries.length()").value(1));
        get("/events/" + event + "/pause-history", "marshal@x.com").andExpect(status().isForbidden());
    }

    @Test
    void aPauseAndACompletionTogetherNeverMoveFrozenProgress() throws Exception {
        token("a@x.com");
        for (int round = 0; round < 3; round++) {
            CountDownLatch go = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(2);
            long target = round == 0 ? activity : round == 1 ? submission : quiz;
            Future<?> p = pool.submit(() -> { go.await(); return pause("a@x.com").andReturn().getResponse().getStatus(); });
            Future<?> c = pool.submit(() -> { go.await(); return complete("a@x.com", target).andReturn().getResponse().getStatus(); });
            go.countDown();
            p.get();
            c.get();
            pool.shutdown();
            int frozen = jdbc.queryForObject("select progress_at_pause from eventqr.pause_record where status = 'OPEN'", Integer.class);
            assertThat(progress(registration)).isEqualTo(frozen);
            resume("marshal@x.com", registration, CODE).andExpect(status().isOk());
        }
    }
}
