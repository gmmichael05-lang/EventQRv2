package com.eventqr.participation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eventqr.core.common.ApiException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class SubmissionStorageServiceTest {
    record Call(String path, String apiKey, String authorization, String contentType, String body) {
    }

    final List<Call> calls = new ArrayList<>();
    HttpServer server;
    @TempDir Path dir;

    /** Stands in for Supabase Storage: answers bucket creation and uploads with the given statuses. */
    String fakeStorage(int bucketStatus, int uploadStatus) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/storage/v1/", x -> {
            String path = x.getRequestURI().getPath();
            calls.add(new Call(path, x.getRequestHeaders().getFirst("apikey"),
                    x.getRequestHeaders().getFirst("Authorization"), x.getRequestHeaders().getFirst("Content-Type"),
                    new String(x.getRequestBody().readAllBytes())));
            x.sendResponseHeaders(path.endsWith("/bucket") ? bucketStatus : uploadStatus, -1);
            x.close();
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "work.pdf", "application/pdf", "%PDF-1.7 hello".getBytes());
    }

    @Test
    void uploadsToAPrivateSupabaseBucket() throws IOException {
        var storage = new SubmissionStorageService(dir.toString(), fakeStorage(200, 200), "secret-key", "submissions");

        String ref = storage.store(storage.check(pdf()));
        storage.store(storage.check(pdf()));

        assertThat(ref).endsWith(".pdf");
        assertThat(calls).hasSize(3); // the bucket is created once, then one upload each time
        assertThat(calls.get(0).path()).isEqualTo("/storage/v1/bucket");
        assertThat(calls.get(0).body()).contains("\"id\":\"submissions\"").contains("\"public\":false");
        Call upload = calls.get(1);
        assertThat(upload.path()).isEqualTo("/storage/v1/object/submissions/" + ref);
        assertThat(upload.apiKey()).isEqualTo("secret-key");
        assertThat(upload.authorization()).isEqualTo("Bearer secret-key");
        assertThat(upload.contentType()).isEqualTo("application/pdf");
        assertThat(upload.body()).isEqualTo("%PDF-1.7 hello");
        assertThat(dir).isEmptyDirectory();
    }

    @Test
    void anExistingBucketIsFine() throws IOException {
        var storage = new SubmissionStorageService(dir.toString(), fakeStorage(400, 200), "secret-key", "submissions");

        assertThat(storage.store(storage.check(pdf()))).endsWith(".pdf");
    }

    @Test
    void aFailedUploadIsReportedNotSwallowed() throws IOException {
        var storage = new SubmissionStorageService(dir.toString(), fakeStorage(200, 403), "wrong-key", "submissions");

        assertThatThrownBy(() -> storage.store(storage.check(pdf())))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("STORAGE_UNAVAILABLE"));
    }

    @Test
    void withoutSupabaseSettingsFilesStayOnThisComputer() throws IOException {
        var storage = new SubmissionStorageService(dir.toString(), "", "", "submissions");

        String ref = storage.store(storage.check(pdf()));

        assertThat(Files.readString(dir.resolve(ref))).isEqualTo("%PDF-1.7 hello");
    }
}
