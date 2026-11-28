package com.sirh.modules.contracts.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class JobSheet extends AuditableEntity {

    private final UUID positionId;
    private final UUID employeeId;
    private String title;
    private String summary;
    private String storageKey;
    private String originalFileName;
    private String contentType;
    private long sizeBytes;
    private String sha256Hash;

    private JobSheet(
            UUID id,
            UUID positionId,
            UUID employeeId,
            String title,
            String summary,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.positionId = Objects.requireNonNull(positionId, "positionId must not be null");
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.title = requireNonBlank(title, "title");
        this.summary = normalizeNullable(summary);
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
    }

    public static JobSheet create(
            UUID positionId,
            UUID employeeId,
            String title,
            String summary,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash) {
        return new JobSheet(
                UuidV7Generator.nextId(),
                positionId,
                employeeId,
                title,
                summary,
                storageKey,
                originalFileName,
                contentType,
                sizeBytes,
                sha256Hash,
                null,
                null,
                null,
                null,
                0L);
    }

    public static JobSheet reconstitute(
            UUID id,
            UUID positionId,
            UUID employeeId,
            String title,
            String summary,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new JobSheet(
                id,
                positionId,
                employeeId,
                title,
                summary,
                storageKey,
                originalFileName,
                contentType,
                sizeBytes,
                sha256Hash,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void updateMetadata(String title, String summary) {
        this.title = requireNonBlank(title, "title");
        this.summary = normalizeNullable(summary);
    }

    public void replaceFile(
            String storageKey, String originalFileName, String contentType, long sizeBytes, String sha256Hash) {
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
    }

    public UUID getPositionId() {
        return positionId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256Hash() {
        return sha256Hash;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeNullable(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
