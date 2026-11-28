package com.eventqr.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Never reads backend/.env, so tests cannot reach Supabase. */
@SpringBootTest(properties = {
        "spring.config.import=",
        "eventqr.jwt.secret=test-only-secret-test-only-secret-123"})
@AutoConfigureMockMvc
@Import(TestDatabase.class)
public abstract class IntegrationTest {
    protected static final String PASSWORD = "Passw0rd!";
    private static final String HASH = new BCryptPasswordEncoder(4).encode(PASSWORD);
    protected static final Duration HOUR = Duration.ofHours(1);

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected MutableClock clock;
    @Autowired
    protected ObjectMapper json;

    private final Map<String, String> tokens = new HashMap<>();

    @BeforeEach
    void emptyDatabase() {
        clock.reset();
        tokens.clear();
        List<String> tables = jdbc.queryForList("""
                select table_name from information_schema.tables
                where table_schema = 'eventqr' and table_type = 'BASE TABLE'
                  and table_name not in ('flyway_schema_history', 'questionnaire_item')""", String.class);
        if (!tables.isEmpty()) {
            // The pause log rejects truncate; replica mode skips that trigger for test cleanup only.
            jdbc.execute("set session_replication_role = replica; truncate "
                    + String.join(", ", tables.stream().map(t -> "eventqr." + t).toList())
                    + " cascade; set session_replication_role = origin");
        }
    }

    // ---- requests

    protected ResultActions call(HttpMethod method, String url, String email, Object body) throws Exception {
        var req = request(method, url);
        if (email != null) {
            req.header("Authorization", "Bearer " + token(email));
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : json.writeValueAsString(body));
        }
        return mvc.perform(req);
    }

    protected ResultActions get(String url, String email) throws Exception {
        return call(HttpMethod.GET, url, email, null);
    }

    protected ResultActions post(String url, String email, Object body) throws Exception {
        return call(HttpMethod.POST, url, email, body);
    }

    protected ResultActions put(String url, String email, Object body) throws Exception {
        return call(HttpMethod.PUT, url, email, body);
    }

    protected ResultActions delete(String url, String email) throws Exception {
        return call(HttpMethod.DELETE, url, email, null);
    }

    protected JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    protected String token(String email) throws Exception {
        String known = tokens.get(email);
        if (known == null) {
            known = read(mvc.perform(request(HttpMethod.POST, "/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(Map.of("email", email, "password", PASSWORD)))))
                    .get("token").asText();
            tokens.put(email, known);
        }
        return known;
    }

    // ---- data

    protected long user(String email, String role) {
        return insert("insert into eventqr.user_account(email, password_hash, full_name, role, created_at) "
                        + "values (?,?,?,?,now()) returning user_id",
                email, HASH, "Name of " + email, role);
    }

    protected long event(long organizerId, Duration startFromNow, Duration endFromNow) {
        Instant now = clock.instant();
        long id = insert("insert into eventqr.event(organizer_id, event_name, venue, starts_at, ends_at, created_at) "
                        + "values (?,?,?,?,?,now()) returning event_id",
                organizerId, "Annual Tech Summit", "Main Auditorium",
                Timestamp.from(now.plus(startFromNow)), Timestamp.from(now.plus(endFromNow)));
        purpose(id, "Entry", "ENTRY");
        purpose(id, "Attendance", "ATTENDANCE");
        return id;
    }

    protected long running(long organizerId) {
        return event(organizerId, HOUR.negated(), HOUR);
    }

    protected long upcoming(long organizerId) {
        return event(organizerId, HOUR, HOUR.multipliedBy(2));
    }

    protected long ended(long organizerId) {
        return event(organizerId, HOUR.multipliedBy(-3), HOUR.negated());
    }

    protected long purpose(long eventId, String name, String type) {
        return insert("insert into eventqr.scan_purpose(event_id, name, purpose_type) values (?,?,?) "
                + "returning scan_purpose_id", eventId, name, type);
    }

    protected long purposeId(long eventId, String type) {
        return jdbc.queryForObject("select scan_purpose_id from eventqr.scan_purpose where event_id = ? "
                + "and purpose_type = ?", Long.class, eventId, type);
    }

    protected long registration(long attendeeId, long eventId) {
        long id = insert("insert into eventqr.event_registration(attendee_id, event_id, registered_at) "
                + "values (?,?,now()) returning registration_id", attendeeId, eventId);
        insert("insert into eventqr.qr_credential(registration_id, qr_value, credential_code, issued_at) "
                + "values (?,?,?,now()) returning qr_credential_id", id, "EQR." + UUID.randomUUID(), "QR-" + id);
        return id;
    }

    protected String qr(long registrationId) {
        return jdbc.queryForObject("select qr_value from eventqr.qr_credential where registration_id = ?",
                String.class, registrationId);
    }

    protected long staff(long eventId, long userId) {
        return insert("insert into eventqr.staff_assignment(event_id, staff_user_id, assignment_status, assigned_at) "
                + "values (?,?,'ACTIVE',now()) returning assignment_id", eventId, userId);
    }

    protected void entered(long registrationId, long staffUserId) {
        insert("insert into eventqr.entry_transaction(registration_id, scanned_by, scanned_at) values (?,?,?) "
                + "returning entry_transaction_id", registrationId, staffUserId, Timestamp.from(clock.instant()));
    }

    protected int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    protected long insert(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }
}
