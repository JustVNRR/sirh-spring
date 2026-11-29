package com.sirh.buildingblocks.infrastructure.storage;

import com.sirh.buildingblocks.application.DataProtectorService;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.domain.DomainError;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Local filesystem FileStorageService implementation (ADR-05).
 * Enforces strict path traversal confinement and encrypts EMPLOYEE_SENSITIVE files with AES-256-GCM before disk write.
 */
public final class LocalFileStorageService implements FileStorageService {

    private static final Pattern SAFE_SEGMENT = Pattern.compile("[^a-zA-Z0-9_-]");

    private final Path rootPath;
    private final DataProtectorService dataProtectorService;

    public LocalFileStorageService(Path rootPath, DataProtectorService dataProtectorService) {
        this.rootPath = rootPath.toAbsolutePath().normalize();
        this.dataProtectorService = dataProtectorService;
    }

    @Override
    public StoredFileMetadata store(
            StorageScope scope, String categoryFolder, String originalFileName, String contentType, byte[] content) {
        String safeCategory = SAFE_SEGMENT
                .matcher(categoryFolder == null ? "general" : categoryFolder)
                .replaceAll("_");
        String extension = extractExtension(originalFileName);
        String uniqueName = UuidV7Generator.nextId() + (extension.isEmpty() ? "" : "." + extension);
        String storageKey = safeCategory + "/" + uniqueName + (scope.isEncrypted() ? ".enc" : "");

        Path target = resolveConfinedPath(scope, storageKey);
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            byte[] payload = scope.isEncrypted() ? dataProtectorService.encryptBytes(content) : content;
            Files.write(target, payload, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return new StoredFileMetadata(
                    storageKey,
                    scope,
                    originalFileName,
                    contentType,
                    content.length,
                    scope.isEncrypted(),
                    sha256Hex(content));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write file to local storage: " + storageKey, e);
        }
    }

    @Override
    public byte[] retrieve(StorageScope scope, String storageKey) {
        Path target = resolveConfinedPath(scope, storageKey);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw new DomainException(DomainError.notFound("file.not_found", "Requested file was not found."));
        }
        try {
            byte[] raw = Files.readAllBytes(target);
            return scope.isEncrypted() ? dataProtectorService.decryptBytes(raw) : raw;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read file from local storage: " + storageKey, e);
        }
    }

    @Override
    public void delete(StorageScope scope, String storageKey) {
        Path target = resolveConfinedPath(scope, storageKey);
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to delete file from local storage: " + storageKey, e);
        }
    }

    @Override
    public boolean isHealthy() {
        try {
            Files.createDirectories(rootPath);
            return Files.isDirectory(rootPath) && Files.isWritable(rootPath);
        } catch (IOException e) {
            return false;
        }
    }

    private Path resolveConfinedPath(StorageScope scope, String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new DomainException(DomainError.validation("file.key.invalid", "Storage key must not be blank."));
        }
        Path scopeRoot = rootPath.resolve(scope.getContainerName()).normalize();
        Path resolved = scopeRoot.resolve(storageKey).normalize();
        if (!resolved.startsWith(scopeRoot) || resolved.equals(scopeRoot)) {
            throw new DomainException(DomainError.validation("file.key.invalid", "Invalid storage path."));
        }
        return resolved;
    }

    private static String extractExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        return SAFE_SEGMENT
                .matcher(fileName.substring(dot + 1).toLowerCase(Locale.ROOT))
                .replaceAll("");
    }

    static String sha256Hex(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 MessageDigest algorithm is unavailable", e);
        }
    }
}
