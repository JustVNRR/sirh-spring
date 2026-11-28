package com.sirh.modules.internallife.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class CommonDocument extends AuditableEntity {

    private UUID companyId;
    private UUID contractTypeId;
    private CommonDocumentCategory category;
    private String title;
    private String description;
    private boolean welcomeKit;
    private boolean archived;
    private String storageKey;
    private String originalFileName;
    private String contentType;
    private long sizeBytes;
    private String sha256Hash;

    private CommonDocument(
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean welcomeKit,
            boolean archived,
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
        this.companyId = companyId;
        this.contractTypeId = contractTypeId;
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.title = requireNonBlank(title, "title");
        this.description = normalizeNullable(description);
        this.welcomeKit = welcomeKit;
        this.archived = archived;
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
    }

    public static CommonDocument create(
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean welcomeKit,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash) {
        return new CommonDocument(
                UuidV7Generator.nextId(),
                companyId,
                contractTypeId,
                category,
                title,
                description,
                welcomeKit,
                false,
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

    public static CommonDocument reconstitute(
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean welcomeKit,
            boolean archived,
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
        return new CommonDocument(
                id,
                companyId,
                contractTypeId,
                category,
                title,
                description,
                welcomeKit,
                archived,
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

    public void updateMetadata(
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean welcomeKit) {
        this.companyId = companyId;
        this.contractTypeId = contractTypeId;
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.title = requireNonBlank(title, "title");
        this.description = normalizeNullable(description);
        this.welcomeKit = welcomeKit;
    }

    public void replaceFile(
            String storageKey, String originalFileName, String contentType, long sizeBytes, String sha256Hash) {
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getContractTypeId() {
        return contractTypeId;
    }

    public CommonDocumentCategory getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isWelcomeKit() {
        return welcomeKit;
    }

    public boolean isArchived() {
        return archived;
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
