package com.sirh.modules.internallife.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class RseIdea extends AuditableEntity {

    private final UUID authorEmployeeId;
    private UUID locationId;
    private String title;
    private String description;
    private RseIdeaStatus status;
    private String hrComment;
    private UUID treatedByUserId;
    private Instant treatedAtUtc;
    private IdeaAttachment attachment;

    public record IdeaAttachment(
            String storageKey, String originalFileName, String contentType, long sizeBytes, String sha256Hash) {
        public IdeaAttachment {
            storageKey = requireNonBlank(storageKey, "storageKey");
            originalFileName = requireNonBlank(originalFileName, "originalFileName");
            contentType = requireNonBlank(contentType, "contentType");
            sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
            if (sizeBytes < 0) {
                throw new IllegalArgumentException("sizeBytes must be >= 0");
            }
        }
    }

    private RseIdea(
            UUID id,
            UUID authorEmployeeId,
            UUID locationId,
            String title,
            String description,
            RseIdeaStatus status,
            String hrComment,
            UUID treatedByUserId,
            Instant treatedAtUtc,
            IdeaAttachment attachment,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.authorEmployeeId = Objects.requireNonNull(authorEmployeeId, "authorEmployeeId must not be null");
        this.locationId = locationId;
        this.title = requireNonBlank(title, "title");
        this.description = requireNonBlank(description, "description");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.hrComment = normalizeNullable(hrComment);
        this.treatedByUserId = treatedByUserId;
        this.treatedAtUtc = treatedAtUtc;
        this.attachment = attachment;
    }

    public static RseIdea create(
            UUID authorEmployeeId, UUID locationId, String title, String description, IdeaAttachment attachment) {
        return new RseIdea(
                UuidV7Generator.nextId(),
                authorEmployeeId,
                locationId,
                title,
                description,
                RseIdeaStatus.SUBMITTED,
                null,
                null,
                null,
                attachment,
                null,
                null,
                null,
                null,
                0L);
    }

    public static RseIdea reconstitute(
            UUID id,
            UUID authorEmployeeId,
            UUID locationId,
            String title,
            String description,
            RseIdeaStatus status,
            String hrComment,
            UUID treatedByUserId,
            Instant treatedAtUtc,
            IdeaAttachment attachment,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new RseIdea(
                id,
                authorEmployeeId,
                locationId,
                title,
                description,
                status,
                hrComment,
                treatedByUserId,
                treatedAtUtc,
                attachment,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void updateByAuthor(UUID locationId, String title, String description) {
        this.locationId = locationId;
        this.title = requireNonBlank(title, "title");
        this.description = requireNonBlank(description, "description");
    }

    public void replaceAttachment(IdeaAttachment attachment) {
        this.attachment = attachment;
    }

    public void treat(RseIdeaStatus nextStatus, String hrComment, UUID treatedByUserId, Instant treatedAtUtc) {
        this.status = Objects.requireNonNull(nextStatus, "nextStatus must not be null");
        this.hrComment = normalizeNullable(hrComment);
        this.treatedByUserId = Objects.requireNonNull(treatedByUserId, "treatedByUserId must not be null");
        this.treatedAtUtc = Objects.requireNonNull(treatedAtUtc, "treatedAtUtc must not be null");
    }

    public UUID getAuthorEmployeeId() {
        return authorEmployeeId;
    }

    public UUID getLocationId() {
        return locationId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public RseIdeaStatus getStatus() {
        return status;
    }

    public String getHrComment() {
        return hrComment;
    }

    public UUID getTreatedByUserId() {
        return treatedByUserId;
    }

    public Instant getTreatedAtUtc() {
        return treatedAtUtc;
    }

    public IdeaAttachment getAttachment() {
        return attachment;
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
