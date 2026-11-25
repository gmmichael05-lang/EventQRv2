package com.eventqr.core.user;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventqr.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class AuthApiTest extends IntegrationTest {

    @Test
    void registrationAlwaysMakesAnAttendee() throws Exception {
        post("/auth/register", null, Map.of("email", "ana@x.com", "password", PASSWORD, "fullName", "Ana",
                "role", "ORGANIZER")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("ATTENDEE"))
                .andExpect(jsonPath("$.token").value(not(emptyOrNullString())));
    }

    @Test
    void emailCaseAndSpacesDoNotMakeAnotherAccount() throws Exception {
        post("/auth/register", null, Map.of("email", " Ana@X.com ", "password", PASSWORD, "fullName", " Ana "))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.user.email").value("ana@x.com"))
                .andExpect(jsonPath("$.user.fullName").value("Ana"));
        post("/auth/register", null, Map.of("email", "ANA@x.com", "password", PASSWORD, "fullName", "Ana"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        post("/auth/login", null, Map.of("email", " aNa@x.com ", "password", PASSWORD))
                .andExpect(status().isOk());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        user("ana@x.com", "ATTENDEE");
        for (String email : new String[]{"ana@x.com", "nobody@x.com"}) {
            post("/auth/login", null, Map.of("email", email, "password", "wrong-password"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"))
                    .andExpect(jsonPath("$.message").value("The email or password is not correct."));
        }
    }

    @Test
    void shortPasswordIsAFieldError() throws Exception {
        post("/auth/register", null, Map.of("email", "ana@x.com", "password", "short", "fullName", "Ana"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void overlongPasswordIsAFieldErrorNotACrash() throws Exception {
        post("/auth/register", null, Map.of("email", "ana@x.com", "password", "é".repeat(60), "fullName", "Ana"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void malformedBodyIsABadRequest() throws Exception {
        post("/auth/login", null, "{not json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void missingAndTamperedTokensAreRefusedInTheErrorFormat() throws Exception {
        user("ana@x.com", "ATTENDEE");
        get("/me", null).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.nextStep").exists());
        mvc.perform(MockMvcRequestBuilders.get("/me").header("Authorization", "Bearer " + token("ana@x.com") + "x"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void roleComesFromTheDatabaseNotTheToken() throws Exception {
        long id = user("ana@x.com", "ATTENDEE");
        get("/me", "ana@x.com").andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ATTENDEE"));
        jdbc.update("update eventqr.user_account set role = 'STAFF' where user_id = ?", id);
        get("/me", "ana@x.com").andExpect(jsonPath("$.role").value("STAFF"));
        jdbc.update("delete from eventqr.user_account where user_id = ?", id);
        get("/me", "ana@x.com").andExpect(status().isUnauthorized());
    }
}
