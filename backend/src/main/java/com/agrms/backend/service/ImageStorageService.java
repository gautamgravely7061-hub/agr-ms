package com.agrms.backend.service;

import com.agrms.backend.exception.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageStorageService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".png", "image/png",
            ".webp", "image/webp");

    private final Path uploadRoot;

    public ImageStorageService(@Value("${app.storage.upload-dir}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public StoredFileMetadata storeCropImage(MultipartFile file, Long farmerId) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file must not be empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Image size must not exceed 5 MB.");
        }

        String originalName = sanitizeOriginalFilename(file.getOriginalFilename());
        String ext = extractExtension(originalName);
        String expectedMime = EXTENSION_TO_MIME.get(ext);
        if (expectedMime == null) {
            throw new IllegalArgumentException("Only JPG, JPEG, PNG, and WEBP images are allowed.");
        }

        String declaredMime = file.getContentType() != null
                ? file.getContentType().toLowerCase(Locale.ROOT)
                : "";
        if (!declaredMime.equals(expectedMime)
                && !(expectedMime.equals("image/jpeg") && declaredMime.equals("image/pjpeg"))) {
            throw new IllegalArgumentException("Image MIME type does not match file extension.");
        }

        byte[] header = readHeaderBytes(file);
        if (!matchesMagicBytes(ext, header)) {
            throw new IllegalArgumentException("Uploaded file content is not a valid JPG, PNG, or WEBP image.");
        }

        String storageKey = UUID.randomUUID() + ext;
        String relativePath = "farmer-" + farmerId + "/" + storageKey;
        Path targetPath = resolveSafePath(relativePath);

        try {
            Files.createDirectories(targetPath.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image on disk.", ex);
        }

        return new StoredFileMetadata(storageKey, relativePath, originalName, expectedMime, file.getSize());
    }

    public Resource loadAsResource(String relativePath) {
        Path targetPath = resolveSafePath(relativePath);
        if (!Files.exists(targetPath) || !Files.isReadable(targetPath)) {
            throw new ResourceNotFoundException("Image file not found on storage.");
        }
        try {
            return new UrlResource(targetPath.toUri());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read image resource.", ex);
        }
    }

    public void deleteIfExists(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path targetPath = resolveSafePath(relativePath);
            Files.deleteIfExists(targetPath);
        } catch (IOException ignored) {
            // Best-effort cleanup when deleting metadata
        }
    }

    private Path resolveSafePath(String relativePath) {
        Path resolved = uploadRoot.resolve(relativePath).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid image storage path.");
        }
        return resolved;
    }

    private String sanitizeOriginalFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "image";
        }
        String baseName = Path.of(filename).getFileName().toString();
        return baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    private byte[] readHeaderBytes(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(12);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to inspect uploaded file.", ex);
        }
    }

    private boolean matchesMagicBytes(String ext, byte[] bytes) {
        if (".jpg".equals(ext) || ".jpeg".equals(ext)) {
            return bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
        }
        if (".png".equals(ext)) {
            return bytes.length >= 8
                    && (bytes[0] & 0xFF) == 0x89
                    && bytes[1] == 'P'
                    && bytes[2] == 'N'
                    && bytes[3] == 'G';
        }
        if (".webp".equals(ext)) {
            return bytes.length >= 12
                    && bytes[0] == 'R'
                    && bytes[1] == 'I'
                    && bytes[2] == 'F'
                    && bytes[3] == 'F'
                    && bytes[8] == 'W'
                    && bytes[9] == 'E'
                    && bytes[10] == 'B'
                    && bytes[11] == 'P';
        }
        return false;
    }

    public record StoredFileMetadata(
            String storageKey,
            String relativePath,
            String originalFilename,
            String contentType,
            long fileSizeBytes) {}
}
