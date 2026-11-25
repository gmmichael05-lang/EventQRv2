package com.eventqr.core.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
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

class ScanApiTest extends IntegrationTest {
    long organizer;
    long event;
    long registration;
    long assignment;

    @BeforeEach
    void setUp() {
        organizer = user("org@x.com", "ORGANIZER");
        long staffId = user("staff@x.com", "STAFF");
        user("stranger@x.com", "STAFF");
        event = running(organizer);
        registration = registration(user("a@x.com", "ATTENDEE"), event);
        assignment = staff(event, staffId);
    }

    Map<String, Object> scan(String qr, long purposeId) {
        return Map.of("qrValue", qr, "scanPurposeId", purposeId);
    }

    @Test
    void entryIsRecordedOnceAndMarksTheAttendeeEntered() throws Exception {
        var body = scan(qr(registration), purposeId(event, "ENTRY"));
        post("/events/" + event + "/scans", "staff@x.com", body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.attendeeName").value("Name of a@x.com"))
                .andExpect(jsonPath("$.purposeName").value("Entry"));
        post("/events/" + event + "/scans", "staff@x.com", body).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_SCAN"));
        assertThat(count("select count(*) from eventqr.entry_transaction")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select current_event_status from eventqr.event_registration", String.class))
                .isEqualTo("ENTERED");
        assertThat(count("select count(*) from eventqr.transaction_log where result = 'ACCEPTED'")).isEqualTo(1);
        assertThat(count("select count(*) from eventqr.transaction_log where result = 'REJECTED'")).isEqualTo(1);
    }

    @Test
    void attendanceAndVisitsAreRecorded() throws Exception {
        long booth = purpose(event, "Sponsor booth", "VISIT");
        post("/events/" + event + "/scans", "staff@x.com", scan(qr(registration), purposeId(event, "ATTENDANCE")))
                .andExpect(status().isCreated());
        post("/events/" + event + "/scans", "staff@x.com", scan(qr(registration), booth))
                .andExpect(status().isCreated());
        post("/events/" + event + "/scans", "staff@x.com", scan(qr(registration), booth))
                .andExpect(status().isConflict());
        assertThat(count("select count(*) from eventqr.attendance_transaction")).isEqualTo(1);
        assertThat(count("select count(*) from eventqr.visit_transaction")).isEqualTo(1);
    }

    @Test
    void badCodesAreRejectedAndLogged() throws Exception {
        long otherEvent = running(organizer);
        long foreign = registration(user("b@x.com", "ATTENDEE"), otherEvent);
        for (String qr : new String[]{"garbage", "https://example.com/?x=1", qr(foreign), "x".repeat(5000), "bad\0byte"}) {
            post("/events/" + event + "/scans", "staff@x.com", scan(qr, purposeId(event, "ENTRY")))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("INVALID_QR"));
        }
        assertThat(count("select count(*) from eventqr.transaction_log where result = 'REJECTED' "
                + "and transaction_type = 'INVALID_QR'")).isEqualTo(5);
        assertThat(count("select count(*) from eventqr.entry_transaction")).isZero();
    }

    @Test
    void onlyAssignedStaffScanAndRemovalTakesEffectAtOnce() throws Exception {
        var body = scan(qr(registration), purposeId(event, "ENTRY"));
        post("/events/" + event + "/scans", "stranger@x.com", body).andExpect(status().isForbidden());
        post("/events/" + event + "/scans", "org@x.com", body).andExpect(status().isForbidden());
        post("/events/" + event + "/scans", "a@x.com", body).andExpect(status().isForbidden());
        token("staff@x.com");
        delete("/events/" + event + "/staff/" + assignment, "org@x.com").andExpect(status().isNoContent());
        post("/events/" + event + "/scans", "staff@x.com", body).andExpect(status().isForbidden());
    }

    @Test
    void endedEventsAndForeignPurposesAreRefused() throws Exception {
        long otherEvent = running(organizer);
        post("/events/" + event + "/scans", "staff@x.com", scan(qr(registration), purposeId(otherEvent, "ENTRY")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PURPOSE_NOT_FOUND"));
        clock.advance(HOUR.multipliedBy(2));
        post("/events/" + event + "/scans", "staff@x.com", scan(qr(registration), purposeId(event, "ENTRY")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EVENT_ENDED"));
    }

    @Test
    void twoPhonesScanningTogetherLeaveOneRecord() throws Exception {
        token("staff@x.com");
        var body = scan(qr(registration), purposeId(event, "ENTRY"));
        int phones = 6;
        ExecutorService pool = Executors.newFixedThreadPool(phones);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < phones; i++) {
            Callable<Integer> one = () -> {
                go.await();
                return post("/events/" + event + "/scans", "staff@x.com", body).andReturn().getResponse().getStatus();
            };
            results.add(pool.submit(one));
        }
        go.countDown();
        List<Integer> codes = new ArrayList<>();
        for (Future<Integer> f : results) {
            codes.add(f.get());
        }
        pool.shutdown();
        assertThat(codes).containsOnlyOnce(201).containsOnly(201, 409);
        assertThat(count("select count(*) from eventqr.entry_transaction")).isEqualTo(1);
    }

    @Test
    void organizersManageScanPurposes() throws Exception {
        post("/events/" + event + "/scan-purposes", "org@x.com", Map.of("name", "Booth 1")).andExpect(
                status().isCreated()).andExpect(jsonPath("$.purposeType").value("VISIT"));
        post("/events/" + event + "/scan-purposes", "org@x.com", Map.of("name", "Booth 1"))
                .andExpect(status().isConflict());
        post("/events/" + event + "/scan-purposes", "staff@x.com", Map.of("name", "Booth 2"))
                .andExpect(status().isForbidden());
        get("/events/" + event + "/scan-purposes", "staff@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        get("/events/" + event + "/scan-purposes", "stranger@x.com").andExpect(status().isForbidden());
    }
}
