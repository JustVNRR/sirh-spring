package com.sirh.modules.humanresources.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public final class EmployeeDocument extends AuditableEntity {

    private final UUID employeeId;
    private EmployeeDocumentCategory category;
    private EmployeeDocumentType documentType;
    private String title;
    private String description;
    private String storageKey;
    private String originalFileName;
    private String contentType;
    private long sizeBytes;
    private String sha256Hash;
    private RqthCertificateDetails rqthDetails;
    private ResidentPermitDetails residentPermitDetails;

    public record RqthCertificateDetails(
            LocalDate expiryDate,
            String workplaceAccommodation,
            Instant expiryReminder30SentAt,
            Instant expiryReminder7SentAt) {
        public RqthCertificateDetails {
            Objects.requireNonNull(expiryDate, "RQTH expiryDate must not be null");
            workplaceAccommodation =
                    (workplaceAccommodation == null || workplaceAccommodation.isBlank())
                            ? null
                            : workplaceAccommodation.trim();
        }
    }

    public record ResidentPermitDetails(
            String permitNumber,
            LocalDate expiryDate,
            Instant expiryReminder30SentAt,
            Instant expiryReminder7SentAt) {
        public ResidentPermitDetails {
            if (permitNumber == null || permitNumber.isBlank()) {
                throw new IllegalArgumentException("Resident permit number must not be blank");
            }
            permitNumber = permitNumber.trim();
            Objects.requireNonNull(expiryDate, "Resident permit expiryDate must not be null");
        }
    }

    private EmployeeDocument(
            UUID id,
            UUID employeeId,
            EmployeeDocumentCategory category,
            EmployeeDocumentType documentType,
            String title,
            String description,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            RqthCertificateDetails rqthDetails,
            ResidentPermitDetails residentPermitDetails,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.documentType = Objects.requireNonNull(documentType, "documentType must not be null");
        this.title = requireNonBlank(title, "title");
        this.description = normalizeNullable(description);
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
        this.rqthDetails = rqthDetails;
        this.residentPermitDetails = residentPermitDetails;
    }

    public static EmployeeDocument create(
            UUID employeeId,
            EmployeeDocumentCategory category,
            EmployeeDocumentType documentType,
            String title,
            String description,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            RqthCertificateDetails rqthDetails,
            ResidentPermitDetails residentPermitDetails) {
        return new EmployeeDocument(
                UuidV7Generator.nextId(),
                employeeId,
                category,
                documentType,
                title,
                description,
                storageKey,
                originalFileName,
                contentType,
                sizeBytes,
                sha256Hash,
                rqthDetails,
                residentPermitDetails,
                null,
                null,
                null,
                null,
                0L);
    }

    public static EmployeeDocument reconstitute(
            UUID id,
            UUID employeeId,
            EmployeeDocumentCategory category,
            EmployeeDocumentType documentType,
            String title,
            String description,
            String storageKey,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            RqthCertificateDetails rqthDetails,
            ResidentPermitDetails residentPermitDetails,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new EmployeeDocument(
                id,
                employeeId,
                category,
                documentType,
                title,
                description,
                storageKey,
                originalFileName,
                contentType,
                sizeBytes,
                sha256Hash,
                rqthDetails,
                residentPermitDetails,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void updateMetadata(
            EmployeeDocumentCategory category,
            EmployeeDocumentType documentType,
            String title,
            String description,
            RqthCertificateDetails rqthDetails,
            ResidentPermitDetails residentPermitDetails) {
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.documentType = Objects.requireNonNull(documentType, "documentType must not be null");
        this.title = requireNonBlank(title, "title");
        this.description = normalizeNullable(description);
        this.rqthDetails = rqthDetails;
        this.residentPermitDetails = residentPermitDetails;
    }

    public void replaceFile(
            String storageKey, String originalFileName, String contentType, long sizeBytes, String sha256Hash) {
        this.storageKey = requireNonBlank(storageKey, "storageKey");
        this.originalFileName = requireNonBlank(originalFileName, "originalFileName");
        this.contentType = requireNonBlank(contentType, "contentType");
        this.sizeBytes = sizeBytes;
        this.sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
    }

    public void markExpiryReminder30Sent(Instant sentAtUtc) {
        Objects.requireNonNull(sentAtUtc, "sentAtUtc must not be null");
        if (this.rqthDetails != null) {
            this.rqthDetails = new RqthCertificateDetails(
                    rqthDetails.expiryDate(),
                    rqthDetails.workplaceAccommodation(),
                    sentAtUtc,
                    rqthDetails.expiryReminder7SentAt());
        }
        if (this.residentPermitDetails != null) {
            this.residentPermitDetails = new ResidentPermitDetails(
                    residentPermitDetails.permitNumber(),
                    residentPermitDetails.expiryDate(),
                    sentAtUtc,
                    residentPermitDetails.expiryReminder7SentAt());
        }
    }

    public void markExpiryReminder7Sent(Instant sentAtUtc) {
        Objects.requireNonNull(sentAtUtc, "sentAtUtc must not be null");
        if (this.rqthDetails != null) {
            this.rqthDetails = new RqthCertificateDetails(
                    rqthDetails.expiryDate(),
                    rqthDetails.workplaceAccommodation(),
                    rqthDetails.expiryReminder30SentAt(),
                    sentAtUtc);
        }
        if (this.residentPermitDetails != null) {
            this.residentPermitDetails = new ResidentPermitDetails(
                    residentPermitDetails.permitNumber(),
                    residentPermitDetails.expiryDate(),
                    residentPermitDetails.expiryReminder30SentAt(),
                    sentAtUtc);
        }
    }

    public boolean isSensitive() {
        return category.isSensitive();
    }

    public boolean isHiddenFromManager() {
        return category.isSensitive() || documentType.isHiddenFromManager();
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public EmployeeDocumentCategory getCategory() {
        return category;
    }

    public EmployeeDocumentType getDocumentType() {
        return documentType;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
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

    public RqthCertificateDetails getRqthDetails() {
        return rqthDetails;
    }

    public ResidentPermitDetails getResidentPermitDetails() {
        return residentPermitDetails;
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
