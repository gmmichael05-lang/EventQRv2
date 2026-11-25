package com.eventqr.core.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EventApiTest extends IntegrationTest {
    long organizer;
    long other;

    @BeforeEach
    void people() {
        organizer = user("org@x.com", "ORGANIZER");
        other = user("org2@x.com", "ORGANIZER");
        user("att@x.com", "ATTENDEE");
        user("staff@x.com", "STAFF");
    }

    Map<String, Object> form(Duration start, Duration end) {
        Map<String, Object> m = new HashMap<>();
        m.put("eventName", "Tech Summit");
        m.put("venue", "Hall A");
        m.put("description", "Talks");
        m.put("startsAt", clock.instant().plus(start).toString());
        m.put("endsAt", clock.instant().plus(end).toString());
        return m;
    }

    @Test
    void onlyOrganizersCreateEvents() throws Exception {
        post("/events", "att@x.com", form(HOUR, HOUR.multipliedBy(2))).andExpect(status().isForbidden());
        post("/events", "staff@x.com", form(HOUR, HOUR.multipliedBy(2))).andExpect(status().isForbidden());
        post("/events", "org@x.com", form(HOUR, HOUR.multipliedBy(2))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.phase").value("UPCOMING"))
                .andExpect(jsonPath("$.organizerId").value(organizer));
    }

    @Test
    void creatingAnEventAddsEntryAndAttendancePurposes() throws Exception {
        long id = read(post("/events", "org@x.com", form(HOUR, HOUR.multipliedBy(2)))).get("eventId").asLong();
        get("/events/" + id + "/scan-purposes", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$[0].purposeType").value("ENTRY"))
                .andExpect(jsonPath("$[1].purposeType").value("ATTENDANCE"));
    }

    @Test
    void endMustBeAfterStart() throws Exception {
        Map<String, Object> f = form(HOUR, HOUR);
        f.put("endsAt", f.get("startsAt"));
        post("/events", "org@x.com", f).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.endsAt").exists());
    }

    @Test
    void blankNameIsAFieldError() throws Exception {
        Map<String, Object> f = form(HOUR, HOUR.multipliedBy(2));
        f.put("eventName", "   ");
        post("/events", "org@x.com", f).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.eventName").exists());
    }

    @Test
    void onlyTheOwnerEditsAndOnlyBeforeTheStart() throws Exception {
        long id = upcoming(organizer);
        put("/events/" + id, "org2@x.com", form(HOUR, HOUR.multipliedBy(3))).andExpect(status().isForbidden());
        put("/events/" + id, "org@x.com", form(HOUR, HOUR.multipliedBy(3))).andExpect(status().isOk());
        long started = running(organizer);
        put("/events/" + started, "org@x.com", form(HOUR, HOUR.multipliedBy(3))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_STARTED"));
        put("/events/999999", "org@x.com", form(HOUR, HOUR.multipliedBy(3))).andExpect(status().isNotFound());
    }

    @Test
    void eachRoleSeesItsOwnList() throws Exception {
        long mine = upcoming(organizer);
        long theirs = running(other);
        long old = ended(other);
        long oldMine = ended(organizer);
        staff(theirs, id("staff@x.com"));
        registration(id("att@x.com"), oldMine);

        assertThat(ids("org@x.com")).containsExactlyInAnyOrder(mine, oldMine);
        assertThat(ids("staff@x.com")).containsExactly(theirs);
        assertThat(ids("att@x.com")).containsExactlyInAnyOrder(mine, theirs, oldMine).doesNotContain(old);
    }

    long id(String email) {
        return jdbc.queryForObject("select user_id from eventqr.user_account where email = ?", Long.class, email);
    }

    java.util.List<Long> ids(String email) throws Exception {
        java.util.List<Long> out = new java.util.ArrayList<>();
        read(get("/events", email).andExpect(status().isOk())).forEach(n -> out.add(n.get("eventId").asLong()));
        return out;
    }
}
