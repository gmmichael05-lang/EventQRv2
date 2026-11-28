package com.eventqr.core.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SampleDataTest extends IntegrationTest {
    @Autowired
    SampleData sample;

    @Test
    void makesOneEventInEachPhaseAndIsSafeToRepeat() throws Exception {
        sample.create(PASSWORD);
        sample.create(PASSWORD);
        List<String> phases = new ArrayList<>();
        read(get("/events", "organizer@eventqr.test")).forEach(e -> phases.add(e.get("phase").asText()));
        assertThat(phases).containsExactlyInAnyOrder("UPCOMING", "RUNNING", "ENDED", "ENDED");
        assertThat(count("select count(*) from eventqr.user_account")).isEqualTo(10);
    }

    @Test
    void staffAndAttendeesCanSignIn() throws Exception {
        sample.create(PASSWORD);
        get("/events", "maria@eventqr.test").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        get("/me/registrations", "john@eventqr.test").andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void theEndedEventHasPeopleWhoAttendedAndOneWhoDidNot() throws Exception {
        sample.create(PASSWORD);
        assertThat(count("select count(*) from eventqr.entry_transaction")).isEqualTo(12);
        assertThat(count("select count(*) from eventqr.event_registration where current_event_status = 'ENTERED'"))
                .isEqualTo(12);
    }

    @Test
    void milestoneEventsAreReadyToTry() throws Exception {
        sample.create(PASSWORD);
        assertThat(count("select count(*) from eventqr.event_milestone_setting where set_status = 'READY'")).isEqualTo(2);
        assertThat(count("select count(*) from eventqr.milestone")).isEqualTo(7);
        assertThat(count("select count(*) from eventqr.marshal_assignment")).isEqualTo(3);
        assertThat(count("select count(*) from eventqr.pause_record where status = 'OPEN'")).isEqualTo(1);
        assertThat(count("select count(*) from eventqr.event_secret_code")).isZero();
        get("/marshal/events", "maria@eventqr.test").andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void refusesAWeakPassword() {
        assertThatThrownBy(() -> sample.create("short")).isInstanceOf(IllegalStateException.class);
    }
}
