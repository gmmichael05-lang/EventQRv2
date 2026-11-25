package com.eventqr.core.certificate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CertificateApiTest extends IntegrationTest {
    long organizer;
    long attendee;
    long staff;

    @BeforeEach
    void setUp() {
        organizer = user("org@x.com", "ORGANIZER");
        attendee = user("a@x.com", "ATTENDEE");
        user("b@x.com", "ATTENDEE");
        staff = user("staff@x.com", "STAFF");
    }

    @Test
    void availableAfterTheEndForThoseWhoAttended() throws Exception {
        long event = running(organizer);
        long reg = registration(attendee, event);
        entered(reg, staff);
        get("/registrations/" + reg + "/certificate", "a@x.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_AVAILABLE_YET"));
        clock.advance(HOUR.multipliedBy(2));
        String first = read(get("/registrations/" + reg + "/certificate", "a@x.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.certificateType").value("ATTENDANCE"))).get("certificateNo").asText();
        String second = read(get("/registrations/" + reg + "/certificate", "a@x.com")).get("certificateNo").asText();
        assertThat(second).isEqualTo(first);
        assertThat(count("select count(*) from eventqr.certificate")).isEqualTo(1);
    }

    @Test
    void notForThoseWhoDidNotAttend() throws Exception {
        long reg = registration(attendee, ended(organizer));
        get("/registrations/" + reg + "/certificate", "a@x.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_ATTENDED"));
    }

    @Test
    void onlyForTheOwner() throws Exception {
        long reg = registration(attendee, ended(organizer));
        entered(reg, staff);
        get("/registrations/" + reg + "/certificate", "b@x.com").andExpect(status().isForbidden());
    }
}
