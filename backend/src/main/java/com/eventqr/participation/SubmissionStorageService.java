package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Stores submissions under random names outside any public folder (design section 8). */
@Service
class SubmissionStorageService {
    static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Map<String, byte[][]> SIGNATURES = Map.of(
            "pdf", new byte[][]{"%PDF".getBytes()},
            "png", new byte[][]{{(byte) 0x89, 'P', 'N', 'G'}},
            "jpg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
            "jpeg", new byte[][]{{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}},
            "docx", new byte[][]{{'P', 'K', 3, 4}},
            "doc", new byte[][]{{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0}});

    private final Path root;

    SubmissionStorageService(@Value("${eventqr.uploads.dir:uploads}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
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
        try (InputStream in = checked.file().getInputStream()) {
            Files.createDirectories(root);
            Files.copy(in, root.resolve(ref), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return ref;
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
