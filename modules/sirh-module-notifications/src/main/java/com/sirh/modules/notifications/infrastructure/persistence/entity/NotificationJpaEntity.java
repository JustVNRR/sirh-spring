package com.sirh.modules.notifications.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationEmailStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "notifications", catalog = "sirh_notifications")
public class NotificationJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "recipient_employee_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID recipientEmployeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private NotificationCategory category;

    @Column(name = "reference_entity", length = 100)
    private String referenceEntity;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "reference_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID referenceId;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "content", nullable = false, length = 2000)
    private String content;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "read_at_utc")
    private Instant readAtUtc;

    @Column(name = "is_visible_in_app", nullable = false)
    private boolean visibleInApp = true;

    @Column(name = "email_sent", nullable = false)
    private boolean emailSent;

    @Column(name = "recipient_email", length = 254)
    private String recipientEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_status", nullable = false, length = 20)
    private NotificationEmailStatus emailStatus;

    @Column(name = "email_attempt_count", nullable = false)
    private int emailAttemptCount;

    @Column(name = "email_last_error", length = 500)
    private String emailLastError;

    @Column(name = "email_sent_at_utc")
    private Instant emailSentAtUtc;

    public NotificationJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getRecipientEmployeeId() {
        return recipientEmployeeId;
    }

    public void setRecipientEmployeeId(UUID recipientEmployeeId) {
        this.recipientEmployeeId = recipientEmployeeId;
    }

    public NotificationCategory getCategory() {
        return category;
    }

    public void setCategory(NotificationCategory category) {
        this.category = category;
    }

    public String getReferenceEntity() {
        return referenceEntity;
    }

    public void setReferenceEntity(String referenceEntity) {
        this.referenceEntity = referenceEntity;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(UUID referenceId) {
        this.referenceId = referenceId;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Instant getReadAtUtc() {
        return readAtUtc;
    }

    public void setReadAtUtc(Instant readAtUtc) {
        this.readAtUtc = readAtUtc;
    }

    public boolean isVisibleInApp() {
        return visibleInApp;
    }

    public void setVisibleInApp(boolean visibleInApp) {
        this.visibleInApp = visibleInApp;
    }

    public boolean isEmailSent() {
        return emailSent;
    }

    public void setEmailSent(boolean emailSent) {
        this.emailSent = emailSent;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public void setRecipientEmail(String recipientEmail) {
        this.recipientEmail = recipientEmail;
    }

    public NotificationEmailStatus getEmailStatus() {
        return emailStatus;
    }

    public void setEmailStatus(NotificationEmailStatus emailStatus) {
        this.emailStatus = emailStatus;
    }

    public int getEmailAttemptCount() {
        return emailAttemptCount;
    }

    public void setEmailAttemptCount(int emailAttemptCount) {
        this.emailAttemptCount = emailAttemptCount;
    }

    public String getEmailLastError() {
        return emailLastError;
    }

    public void setEmailLastError(String emailLastError) {
        this.emailLastError = emailLastError;
    }

    public Instant getEmailSentAtUtc() {
        return emailSentAtUtc;
    }

    public void setEmailSentAtUtc(Instant emailSentAtUtc) {
        this.emailSentAtUtc = emailSentAtUtc;
    }
}
