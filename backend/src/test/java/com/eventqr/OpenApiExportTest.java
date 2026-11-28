package com.eventqr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.eventqr.support.TestDatabase;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Writes docs/api/openapi.json, the contract the Android app is built against. */
@SpringBootTest(properties = {"spring.config.import=", "eventqr.jwt.secret=test-only-secret-test-only-secret-123",
        "EVENTQR_API_DOCS=true"})
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class OpenApiExportTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    @Test
    void exportsTheContract() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        JsonNode api = json.readTree(body);
        JsonNode paths = api.get("paths");
        assertThat(paths.has("/events/{eventId}/milestones")).isTrue();
        assertThat(paths.has("/marshal/events/{eventId}/resumes")).isTrue();
        assertThat(paths.has("/events/{eventId}/questionnaire/responses")).isTrue();
        assertThat(body).doesNotContain("\"name\":\"user\"");
        Path out = Path.of("..", "docs", "api", "openapi.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, json.writerWithDefaultPrettyPrinter().writeValueAsString(api) + "\n");
    }
}
