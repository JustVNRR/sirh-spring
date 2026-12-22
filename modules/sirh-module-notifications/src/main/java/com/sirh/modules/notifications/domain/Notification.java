package com.sirh.modules.notifications.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Notification extends AuditableEntity {

    public static final int MAX_EMAIL_ERROR_LENGTH = 500;
    private static final String DEFAULT_EMAIL_ERROR = "Unknown email delivery error.";

    private final UUID recipientEmployeeId;
    private final NotificationCategory category;
    private final String referenceEntity;
    private final UUID referenceId;
    private final String subject;
    private final String content;
    private boolean read;
    private Instant readAtUtc;
    private final boolean visibleInApp;
    private boolean emailSent;
    private final String recipientEmail;
    private NotificationEmailStatus emailStatus;
    private int emailAttemptCount;
    private String emailLastError;
    private Instant emailSentAtUtc;

    private Notification(
            UUID id,
            UUID recipientEmployeeId,
            NotificationCategory category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            boolean read,
            Instant readAtUtc,
            boolean visibleInApp,
            boolean emailSent,
            String recipientEmail,
            NotificationEmailStatus emailStatus,
            int emailAttemptCount,
            String emailLastError,
            Instant emailSentAtUtc,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.recipientEmployeeId = Objects.requireNonNull(recipientEmployeeId, "recipientEmployeeId must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.referenceEntity = normalizeOptional(referenceEntity);
        this.referenceId = referenceId;
        this.subject = requireNonBlank(subject, "subject");
        this.content = requireNonBlank(content, "content");
        this.read = read;
        this.readAtUtc = readAtUtc;
        this.visibleInApp = visibleInApp;
        this.emailSent = emailSent;
        this.recipientEmail = normalizeOptional(recipientEmail);
        this.emailStatus = Objects.requireNonNull(emailStatus, "emailStatus must not be null");
        this.emailAttemptCount = emailAttemptCount;
        this.emailLastError = normalizeOptional(emailLastError);
        this.emailSentAtUtc = emailSentAtUtc;
    }

    public static Notification create(
            UUID recipientEmployeeId,
            NotificationCategory category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            String recipientEmail,
            boolean sendEmail) {
        return create(
                recipientEmployeeId,
                category,
                referenceEntity,
                referenceId,
                subject,
                content,
                recipientEmail,
                sendEmail,
                true);
    }

    public static Notification create(
            UUID recipientEmployeeId,
            NotificationCategory category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            String recipientEmail,
            boolean sendEmail,
            boolean visibleInApp) {
        String normalizedEmail = normalizeOptional(recipientEmail);
        boolean requestEmail = sendEmail && normalizedEmail != null;
        return new Notification(
                UuidV7Generator.nextId(),
                recipientEmployeeId,
                category,
                referenceEntity,
                referenceId,
                subject,
                content,
                false,
                null,
                visibleInApp,
                false,
                requestEmail ? normalizedEmail : null,
                requestEmail ? NotificationEmailStatus.PENDING : NotificationEmailStatus.NOT_REQUESTED,
                0,
                null,
                null,
                null,
                null,
                null,
                null,
                0L);
    }

    public static Notification reconstitute(
            UUID id,
            UUID recipientEmployeeId,
            NotificationCategory category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            boolean read,
            Instant readAtUtc,
            boolean visibleInApp,
            boolean emailSent,
            String recipientEmail,
            NotificationEmailStatus emailStatus,
            int emailAttemptCount,
            String emailLastError,
            Instant emailSentAtUtc,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new Notification(
                id,
                recipientEmployeeId,
                category,
                referenceEntity,
                referenceId,
                subject,
                content,
                read,
                readAtUtc,
                visibleInApp,
                emailSent,
                recipientEmail,
                emailStatus,
                emailAttemptCount,
                emailLastError,
                emailSentAtUtc,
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

    public void markEmailSent(Instant sentAtUtc) {
        this.emailSent = true;
        this.emailStatus = NotificationEmailStatus.SENT;
        this.emailSentAtUtc = Objects.requireNonNull(sentAtUtc, "sentAtUtc must not be null");
        this.emailAttemptCount++;
        this.emailLastError = null;
    }

    public void markEmailFailed(String errorMessage) {
        this.emailSent = false;
        this.emailStatus = NotificationEmailStatus.FAILED;
        this.emailAttemptCount++;
        if (errorMessage == null || errorMessage.isBlank()) {
            this.emailLastError = DEFAULT_EMAIL_ERROR;
            return;
        }
        String trimmed = errorMessage.trim();
        this.emailLastError =
                trimmed.length() <= MAX_EMAIL_ERROR_LENGTH ? trimmed : trimmed.substring(0, MAX_EMAIL_ERROR_LENGTH);
    }

    public UUID getRecipientEmployeeId() {
        return recipientEmployeeId;
    }

    public NotificationCategory getCategory() {
        return category;
    }

    public String getReferenceEntity() {
        return referenceEntity;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public String getSubject() {
        return subject;
    }

    public String getContent() {
        return content;
    }

    public boolean isRead() {
        return read;
    }

    public Instant getReadAtUtc() {
        return readAtUtc;
    }

    public boolean isVisibleInApp() {
        return visibleInApp;
    }

    public boolean isEmailSent() {
        return emailSent;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public NotificationEmailStatus getEmailStatus() {
        return emailStatus;
    }

    public int getEmailAttemptCount() {
        return emailAttemptCount;
    }

    public String getEmailLastError() {
        return emailLastError;
    }

    public Instant getEmailSentAtUtc() {
        return emailSentAtUtc;
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
