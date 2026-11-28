package com.sirh.modules.health.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Notification extends AuditableEntity {

    private final UUID employeeId;
    private final NotificationCategory category;
    private final String title;
    private final String message;
    private final UUID referenceId;
    private boolean read;
    private Instant readAtUtc;

    private Notification(
            UUID id,
            UUID employeeId,
            NotificationCategory category,
            String title,
            String message,
            UUID referenceId,
            boolean read,
            Instant readAtUtc,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.title = requireNonBlank(title, "title");
        this.message = requireNonBlank(message, "message");
        this.referenceId = referenceId;
        this.read = read;
        this.readAtUtc = readAtUtc;
    }

    public static Notification create(
            UUID employeeId, NotificationCategory category, String title, String message, UUID referenceId) {
        return new Notification(
                UuidV7Generator.nextId(),
                employeeId,
                category,
                title,
                message,
                referenceId,
                false,
                null,
                null,
                null,
                null,
                null,
                0L);
    }

    public static Notification reconstitute(
            UUID id,
            UUID employeeId,
            NotificationCategory category,
            String title,
            String message,
            UUID referenceId,
            boolean read,
            Instant readAtUtc,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new Notification(
                id,
                employeeId,
                category,
                title,
                message,
                referenceId,
                read,
                readAtUtc,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void markAsRead(Instant readAtUtc) {
        if (!this.read) {
            this.read = true;
            this.readAtUtc = Objects.requireNonNull(readAtUtc, "readAtUtc must not be null");
        }
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public NotificationCategory getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public boolean isRead() {
        return read;
    }

    public Instant getReadAtUtc() {
        return readAtUtc;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
