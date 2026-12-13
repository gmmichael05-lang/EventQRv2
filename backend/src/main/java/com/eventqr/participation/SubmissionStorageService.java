package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores submissions under random names outside any public folder (design section 8): in a private Supabase Storage
 * bucket when SUPABASE_URL and SUPABASE_SERVICE_KEY are set, otherwise in a folder on this computer. A host such as
 * Render forgets its own folder on every restart, so a deployed server needs the bucket.
 */
@Service
class SubmissionStorageService {
    private static final Logger log = LoggerFactory.getLogger(SubmissionStorageService.class);
    static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Map<String, byte[][]> SIGNATURES = Map.of(
            "pdf", new byte[][]{"%PDF".getBytes()},
            "png", new byte[][]{{(byte) 0x89, 'P', 'N', 'G'}},
            "jpg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
            "jpeg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
            "docx", new byte[][]{{'P', 'K', 3, 4}},
            "doc", new byte[][]{{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0}});
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "pdf", "application/pdf", "png", "image/png", "jpg", "image/jpeg", "jpeg", "image/jpeg",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "doc", "application/msword");

    private final Path root;
    private final String supabaseUrl;
    private final String serviceKey;
    private final String bucket;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private volatile boolean bucketReady;

    SubmissionStorageService(@Value("${eventqr.uploads.dir:uploads}") String dir,
                             @Value("${SUPABASE_URL:}") String supabaseUrl,
                             @Value("${SUPABASE_SERVICE_KEY:}") String serviceKey,
                             @Value("${eventqr.uploads.bucket:submissions}") String bucket) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.supabaseUrl = supabaseUrl.strip().replaceAll("/+$", "");
        this.serviceKey = serviceKey.strip();
        this.bucket = bucket;
    }

    /** Checks the file and returns it as bytes plus its extension, before anything is saved. */
    Checked check(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("FILE_MISSING", "Choose a file to submit.", "Attach the required file.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("FILE_TOO_LARGE", "The file is larger than 10 MB.", "Choose a smaller file.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        byte[][] signatures = SIGNATURES.get(ext);
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(8);
            boolean ok = signatures != null && Arrays.stream(signatures).anyMatch(s -> startsWith(head, s));
            if (!ok) {
                throw ApiException.badRequest("FILE_TYPE", "Only PDF, image (JPG or PNG) or Word documents are accepted.",
                        "Choose a PDF, image or document file.");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new Checked(file, ext);
    }

    String store(Checked checked) {
        String ref = UUID.randomUUID() + "." + checked.ext();
        if (!supabaseUrl.isEmpty() && !serviceKey.isEmpty()) {
            upload(ref, checked);
            return ref;
        }
        try (InputStream in = checked.file().getInputStream()) {
            Files.createDirectories(root);
            Files.copy(in, root.resolve(ref), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return ref;
    }

    private void upload(String ref, Checked checked) {
        try {
            createBucketOnce();
            HttpResponse<String> response = send("/storage/v1/object/" + bucket + "/" + ref,
                    CONTENT_TYPES.get(checked.ext()), BodyPublishers.ofByteArray(checked.file().getBytes()));
            if (response.statusCode() / 100 != 2) {
                log.error("Supabase Storage refused an upload: {} {}", response.statusCode(), response.body());
                throw unavailable();
            }
        } catch (IOException e) {
            log.error("Supabase Storage could not be reached", e);
            throw unavailable();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        }
    }

    /** The bucket is private. A refusal usually means it already exists; if not, the upload reports the problem. */
    private void createBucketOnce() throws IOException, InterruptedException {
        if (!bucketReady) {
            send("/storage/v1/bucket", "application/json", BodyPublishers.ofString(
                    "{\"id\":\"" + bucket + "\",\"name\":\"" + bucket + "\",\"public\":false}"));
            bucketReady = true;
        }
    }

    private HttpResponse<String> send(String path, String contentType, HttpRequest.BodyPublisher body)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(supabaseUrl + path))
                .timeout(Duration.ofSeconds(60))
                .header("apikey", serviceKey)
                .header("Authorization", "Bearer " + serviceKey)
                .header("Content-Type", contentType)
                .POST(body)
                .build();
        return http.send(request, BodyHandlers.ofString());
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE", "The file could not be saved.",
                "Try again. If it keeps failing, tell the organizer.");
    }

    record Checked(MultipartFile file, String ext) {
    }

    private static boolean startsWith(byte[] head, byte[] signature) {
        if (head.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (head[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
