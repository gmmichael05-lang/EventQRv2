package com.eventqr.participation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.ExtensionTest;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardApiTest extends ExtensionTest {

    @BeforeEach
    void setUp() throws Exception {
        runningEventWithMilestones();
        complete("a@x.com", activity);
        pause("a@x.com");
        complete("a@x.com", quiz);
        clock.advance(Duration.ofMinutes(5));
        resume("marshal@x.com", registration, CODE);
    }

    @Test
    void summaryCountsStatusesAndFlags() throws Exception {
        get("/events/" + event + "/milestone-dashboard", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.attendees").value(2))
                .andExpect(jsonPath("$.summary.active").value(1))
                .andExpect(jsonPath("$.summary.notStarted").value(1))
                .andExpect(jsonPath("$.summary.flaggedAttempts").value(1))
                .andExpect(jsonPath("$.summary.averageProgressPct").value(10.0))
                .andExpect(jsonPath("$.summary.avgResumeMs").value(4000))
                .andExpect(jsonPath("$.attendees[0].proposedType").value("PARTICIPATION"));
        get("/events/" + event + "/milestone-dashboard", "marshal@x.com").andExpect(status().isForbidden());
    }

    @Test
    void timelineIsInTimeOrder() throws Exception {
        get("/registrations/" + registration + "/timeline", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$[0].kind").value("ENTRY"))
                .andExpect(jsonPath("$[1].kind").value("COMPLETION"))
                .andExpect(jsonPath("$[2].kind").value("PAUSE"))
                .andExpect(jsonPath("$[3].kind").value("FLAG"))
                .andExpect(jsonPath("$[4].kind").value("RESUME"))
                .andExpect(jsonPath("$[4].detail").value("Marshal Name of marshal@x.com, paused 5 min, took 4 s"));
        get("/registrations/" + registration + "/timeline", "a@x.com").andExpect(status().isForbidden());
    }

    @Test
    void pauseSpanReadsInMinutesAndHours() {
        java.time.Instant t = java.time.Instant.parse("2026-11-28T08:00:00Z");
        org.assertj.core.api.Assertions.assertThat(AttendeeTimelineBuilder.pausedFor(t, t.plusSeconds(42))).isEqualTo(", paused 42 s");
        org.assertj.core.api.Assertions.assertThat(AttendeeTimelineBuilder.pausedFor(t, t.plusSeconds(1497))).isEqualTo(", paused 24 min");
        org.assertj.core.api.Assertions.assertThat(AttendeeTimelineBuilder.pausedFor(t, t.plusSeconds(3900))).isEqualTo(", paused 1 h 5 min");
        org.assertj.core.api.Assertions.assertThat(AttendeeTimelineBuilder.pausedFor(null, t)).isEmpty();
    }

    @Test
    void csvHasOneRowPerAttendeeAndNoFormulas() throws Exception {
        jdbc.update("update eventqr.user_account set full_name = '=HYPERLINK(\"x\")' where user_id = ?", attendee2);
        String csv = get("/events/" + event + "/milestone-report?format=csv", "org@x.com").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿");
        csv = csv.substring(1);
        String[] lines = csv.strip().split("\r?\n");
        assertThat(lines[0]).startsWith("Attendee ID,Attendee name,Participation status")
                .contains("Attend opening keynote").contains("Progress %").contains("Organizer manual check");
        assertThat(lines).hasSize(3);
        assertThat(csv).contains("'=HYPERLINK").doesNotContain(",=HYPERLINK");
    }

    @Test
    void pdfReportIsAPdf() throws Exception {
        byte[] pdf = get("/events/" + event + "/milestone-report?format=pdf", "org@x.com").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        get("/events/" + event + "/milestone-report?format=xls", "org@x.com").andExpect(status().isBadRequest());
    }
}
