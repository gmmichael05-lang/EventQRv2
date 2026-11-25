package com.eventqr.core.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RegistrationApiTest extends IntegrationTest {
    long organizer;
    long event;

    @BeforeEach
    void setUp() {
        organizer = user("org@x.com", "ORGANIZER");
        user("org2@x.com", "ORGANIZER");
        user("a@x.com", "ATTENDEE");
        user("b@x.com", "ATTENDEE");
        user("staff@x.com", "STAFF");
        event = upcoming(organizer);
    }

    @Test
    void attendeeRegistersOnceAndGetsAnUnguessableQr() throws Exception {
        long a = read(post("/events/" + event + "/registrations", "a@x.com", Map.of())
                .andExpect(status().isCreated())).get("registrationId").asLong();
        long b = read(post("/events/" + event + "/registrations", "b@x.com", Map.of())).get("registrationId").asLong();
        post("/events/" + event + "/registrations", "a@x.com", Map.of()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_REGISTERED"));

        String qrA = read(get("/registrations/" + a + "/qr", "a@x.com").andExpect(status().isOk()))
                .get("qrValue").asText();
        String qrB = read(get("/registrations/" + b + "/qr", "b@x.com")).get("qrValue").asText();
        assertThat(qrA).startsWith("EQR.").hasSizeGreaterThanOrEqualTo(36).isNotEqualTo(qrB);
    }

    @Test
    void anotherPersonsQrIsRefusedWithoutLeakingAnything() throws Exception {
        long a = registration(id("a@x.com"), event);
        for (String email : new String[]{"b@x.com", "staff@x.com", "org2@x.com"}) {
            get("/registrations/" + a + "/qr", email).andExpect(status().isForbidden())
                    .andExpect(content().string(not(containsString("EQR."))))
                    .andExpect(content().string(not(containsString("a@x.com"))));
        }
        get("/registrations/999999/qr", "a@x.com").andExpect(status().isNotFound());
    }

    @Test
    void onlyAttendeesRegisterAndOnlyBeforeTheEventEnds() throws Exception {
        post("/events/" + event + "/registrations", "org@x.com", Map.of()).andExpect(status().isForbidden());
        post("/events/" + event + "/registrations", "staff@x.com", Map.of()).andExpect(status().isForbidden());
        post("/events/" + ended(organizer) + "/registrations", "a@x.com", Map.of()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_ENDED"));
        post("/events/999999/registrations", "a@x.com", Map.of()).andExpect(status().isNotFound());
    }

    @Test
    void listsAreLimitedToTheOrganizerAndToTheAttendee() throws Exception {
        registration(id("a@x.com"), event);
        get("/events/" + event + "/registrations", "org@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        get("/events/" + event + "/registrations", "org2@x.com").andExpect(status().isForbidden());
        get("/events/" + event + "/registrations", "a@x.com").andExpect(status().isForbidden());
        get("/me/registrations", "a@x.com").andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].event.eventId").value(event));
        get("/me/registrations", "b@x.com").andExpect(jsonPath("$.length()").value(0));
    }

    long id(String email) {
        return jdbc.queryForObject("select user_id from eventqr.user_account where email = ?", Long.class, email);
    }
}
