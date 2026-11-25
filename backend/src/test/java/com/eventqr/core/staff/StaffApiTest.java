package com.eventqr.core.staff;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StaffApiTest extends IntegrationTest {
    long event;

    @BeforeEach
    void setUp() {
        long organizer = user("org@x.com", "ORGANIZER");
        user("org2@x.com", "ORGANIZER");
        user("staff@x.com", "STAFF");
        user("att@x.com", "ATTENDEE");
        event = upcoming(organizer);
    }

    @Test
    void organizerAddsListsAndRemovesStaff() throws Exception {
        long id = read(post("/events/" + event + "/staff", "org@x.com", Map.of("email", " Staff@x.com "))
                .andExpect(status().isCreated())).get("assignmentId").asLong();
        post("/events/" + event + "/staff", "org@x.com", Map.of("email", "staff@x.com"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_STAFF"));
        get("/events/" + event + "/staff", "org@x.com").andExpect(jsonPath("$.length()").value(1));
        delete("/events/" + event + "/staff/" + id, "org@x.com").andExpect(status().isNoContent());
        get("/events/" + event + "/staff", "org@x.com").andExpect(jsonPath("$.length()").value(0));
        post("/events/" + event + "/staff", "org@x.com", Map.of("email", "staff@x.com"))
                .andExpect(status().isCreated());
    }

    @Test
    void onlyStaffAccountsCanBeAdded() throws Exception {
        for (String email : new String[]{"att@x.com", "nobody@x.com"}) {
            post("/events/" + event + "/staff", "org@x.com", Map.of("email", email))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("STAFF_NOT_FOUND"));
        }
    }

    @Test
    void otherOrganizersHaveNoAccess() throws Exception {
        get("/events/" + event + "/staff", "org2@x.com").andExpect(status().isForbidden());
        post("/events/" + event + "/staff", "org2@x.com", Map.of("email", "staff@x.com"))
                .andExpect(status().isForbidden());
        long id = read(post("/events/" + event + "/staff", "org@x.com", Map.of("email", "staff@x.com")))
                .get("assignmentId").asLong();
        delete("/events/" + event + "/staff/" + id, "org2@x.com").andExpect(status().isForbidden());
    }

    @Test
    void anAssignmentOfAnotherEventCannotBeRemovedThroughThisOne() throws Exception {
        long otherEvent = upcoming(user("org3@x.com", "ORGANIZER"));
        long foreign = staff(otherEvent, user("s2@x.com", "STAFF"));
        delete("/events/" + event + "/staff/" + foreign, "org@x.com").andExpect(status().isNotFound());
    }
}
