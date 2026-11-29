package com.sirh.buildingblocks.infrastructure.storage;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.domain.DomainError;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates file uploads by checking size limit, extension allowlist, and real binary magic bytes
 * (%PDF-, PNG, JPEG, WebP) to reject spoofed payloads with 400 Bad Request (ADR-05).
 */
public final class MagicBytesFileValidator implements FileValidator {

    public static final Set<String> DEFAULT_ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");

    private static final Pattern UNSAFE_FILENAME_CHARS = Pattern.compile("[^a-zA-Z0-9._-]");
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG_MAGIC = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_MAGIC = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] RIFF_MAGIC = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_MAGIC = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
            "pdf", "application/pdf",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp");

    private final long maxFileSizeBytes;

    public MagicBytesFileValidator(long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    @Override
    public ValidatedFile validate(String originalFileName, byte[] content, Set<String> allowedExtensions) {
        if (originalFileName == null || originalFileName.isBlank()) {
            throw new DomainException(DomainError.validation("file.name.required", "File name is required."));
        }
        if (content == null || content.length == 0) {
            throw new DomainException(DomainError.validation("file.empty", "Uploaded file must not be empty."));
        }
        if (content.length > maxFileSizeBytes) {
            throw new DomainException(DomainError.validation(
                    "file.too_large", "Uploaded file exceeds maximum allowed size of " + maxFileSizeBytes + " bytes."));
        }

        String sanitized = sanitizeFileName(originalFileName);
        String extension = extractExtension(sanitized);
        Set<String> effectiveAllowed = (allowedExtensions == null || allowedExtensions.isEmpty())
                ? DEFAULT_ALLOWED_EXTENSIONS
                : allowedExtensions;

        if (extension.isEmpty() || !effectiveAllowed.contains(extension)) {
            throw new DomainException(DomainError.validation(
                    "file.extension.not_allowed", "File extension '." + extension + "' is not allowed."));
        }

        String detectedMime = detectMimeByMagicBytes(content);
        String expectedMime = EXTENSION_TO_MIME.get(extension);
        if (detectedMime == null || expectedMime == null || !expectedMime.equals(detectedMime)) {
            throw new DomainException(DomainError.validation(
                    "file.magic_bytes.mismatch",
                    "Uploaded file binary signature does not match declared extension '." + extension + "'."));
        }

        return new ValidatedFile(sanitized, extension, detectedMime, content.length);
    }

    private static String sanitizeFileName(String rawName) {
        String baseName = rawName.replace('\\', '/');
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        String cleaned = UNSAFE_FILENAME_CHARS.matcher(baseName.trim()).replaceAll("_");
        if (cleaned.length() > 180) {
            cleaned = cleaned.substring(cleaned.length() - 180);
        }
        return cleaned;
    }

    private static String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String detectMimeByMagicBytes(byte[] bytes) {
        if (startsWith(bytes, PDF_MAGIC)) {
            return "application/pdf";
        }
        if (startsWith(bytes, PNG_MAGIC)) {
            return "image/png";
        }
        if (startsWith(bytes, JPEG_MAGIC)) {
            return "image/jpeg";
        }
        if (bytes.length >= 12 && startsWith(bytes, RIFF_MAGIC) && matchesAt(bytes, 8, WEBP_MAGIC)) {
            return "image/webp";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return matchesAt(data, 0, prefix);
    }

    private static boolean matchesAt(byte[] data, int offset, byte[] signature) {
        if (data.length < offset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (data[offset + i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
