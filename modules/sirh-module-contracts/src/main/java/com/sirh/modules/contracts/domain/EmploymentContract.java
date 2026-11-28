package com.sirh.modules.contracts.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public final class EmploymentContract extends AuditableEntity {

    private final UUID positionId;
    private final UUID employeeId;
    private final UUID contractTypeId;
    private final UUID contractModelId;
    private String title;
    private ContractStatus status;
    private LocalDate signedAt;
    private String storageKey;
    private String originalFileName;
    private String contentType;
    private long sizeBytes;
    private String sha256Hash;
    private boolean generated;

    private EmploymentContract(
            UUID id,
            UUID positionId,
            UUID employeeId,
            UUID contractTypeId,
            UUID contractModelId,
            String title,
            ContractStatus status,
            LocalDate signedAt,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            boolean generated,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.positionId = Objects.requireNonNull(positionId, "positionId must not be null");
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.contractTypeId = Objects.requireNonNull(contractTypeId, "contractTypeId must not be null");
        this.contractModelId = contractModelId;
        this.title = requireNonBlank(title, "title");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.signedAt = signedAt;
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
        this.generated = generated;
    }

    public static EmploymentContract create(
            UUID positionId,
            UUID employeeId,
            UUID contractTypeId,
            UUID contractModelId,
            String title,
            ContractStatus status,
            LocalDate signedAt,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            boolean generated) {
        return new EmploymentContract(
                UuidV7Generator.nextId(),
                positionId,
                employeeId,
                contractTypeId,
                contractModelId,
                title,
                status,
                signedAt,
                storageKey,
                originalFileName,
                contentType,
                sizeBytes,
                sha256Hash,
                generated,
                null,
                null,
                null,
                null,
                0L);
    }

    public static EmploymentContract reconstitute(
            UUID id,
            UUID positionId,
            UUID employeeId,
            UUID contractTypeId,
            UUID contractModelId,
            String title,
            ContractStatus status,
            LocalDate signedAt,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            boolean generated,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new EmploymentContract(
                id,
                positionId,
                employeeId,
                contractTypeId,
                contractModelId,
                title,
                status,
                signedAt,
                storageKey,
                originalFileName,
                contentType,
                sizeBytes,
                sha256Hash,
                generated,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void updateDetails(String title, ContractStatus status, LocalDate signedAt) {
        this.title = requireNonBlank(title, "title");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.signedAt = signedAt;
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

    public UUID getContractTypeId() {
        return contractTypeId;
    }

    public UUID getContractModelId() {
        return contractModelId;
    }

    public String getTitle() {
        return title;
    }

    public ContractStatus getStatus() {
        return status;
    }

    public LocalDate getSignedAt() {
        return signedAt;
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

    public boolean isGenerated() {
        return generated;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
