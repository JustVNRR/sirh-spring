package com.sirh.modules.notifications.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationEntityTest {

    @Test
    void createSetsEmailStatusPendingOnlyWhenSendEmailAndRecipientEmailPresent() {
        UUID empId = UUID.randomUUID();

        Notification withEmail = Notification.create(
                empId,
                NotificationCategory.MEDICAL_VISIT_REMINDER,
                "MedicalVisit",
                UUID.randomUUID(),
                "Rappel",
                "Message",
                "  camille@nova.fr  ",
                true);
        assertThat(withEmail.getEmailStatus()).isEqualTo(NotificationEmailStatus.PENDING);
        assertThat(withEmail.getRecipientEmail()).isEqualTo("camille@nova.fr");
        assertThat(withEmail.isEmailSent()).isFalse();

        Notification withoutEmail = Notification.create(
                empId, NotificationCategory.RSE_UPDATE, "RseIdea", UUID.randomUUID(), "RSE", "Statut", null, true);
        assertThat(withoutEmail.getEmailStatus()).isEqualTo(NotificationEmailStatus.NOT_REQUESTED);
        assertThat(withoutEmail.getRecipientEmail()).isNull();

        Notification disabledEmail = Notification.create(
                empId, NotificationCategory.SYSTEM, null, null, "System", "Body", "camille@nova.fr", false);
        assertThat(disabledEmail.getEmailStatus()).isEqualTo(NotificationEmailStatus.NOT_REQUESTED);
        assertThat(disabledEmail.getRecipientEmail()).isNull();
    }

    @Test
    void markAsReadIsIdempotentAndPreservesFirstTimestamp() {
        Notification notification = Notification.create(
                UUID.randomUUID(), NotificationCategory.SYSTEM, null, null, "Titre", "Contenu", null, false);
        Instant first = Instant.parse("2026-12-10T08:00:00Z");
        Instant second = Instant.parse("2026-12-10T09:00:00Z");

        notification.markAsRead(first);
        notification.markAsRead(second);

        assertThat(notification.isRead()).isTrue();
        assertThat(notification.getReadAtUtc()).isEqualTo(first);
    }

    @Test
    void markEmailFailedTruncatesTo500CharsAndMarkEmailSentClearsError() {
        Notification notification = Notification.create(
                UUID.randomUUID(),
                NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                "RqthCertificate",
                UUID.randomUUID(),
                "RQTH",
                "Expire",
                "hr@nova.fr",
                true);

        notification.markEmailFailed("   ");
        assertThat(notification.getEmailStatus()).isEqualTo(NotificationEmailStatus.FAILED);
        assertThat(notification.getEmailAttemptCount()).isEqualTo(1);
        assertThat(notification.getEmailLastError()).isEqualTo("Unknown email delivery error.");

        String longError = "X".repeat(700);
        notification.markEmailFailed(longError);
        assertThat(notification.getEmailAttemptCount()).isEqualTo(2);
        assertThat(notification.getEmailLastError()).hasSize(Notification.MAX_EMAIL_ERROR_LENGTH);

        Instant sentAt = Instant.parse("2026-12-10T10:00:00Z");
        notification.markEmailSent(sentAt);
        assertThat(notification.getEmailStatus()).isEqualTo(NotificationEmailStatus.SENT);
        assertThat(notification.isEmailSent()).isTrue();
        assertThat(notification.getEmailAttemptCount()).isEqualTo(3);
        assertThat(notification.getEmailLastError()).isNull();
        assertThat(notification.getEmailSentAtUtc()).isEqualTo(sentAt);
    }

    @Test
    void notificationCategorySupportsCamelCaseJsonValueAndCaseInsensitiveParsing() {
        assertThat(NotificationCategory.MEDICAL_VISIT_REMINDER.getJsonValue()).isEqualTo("medicalVisitReminder");
        assertThat(NotificationCategory.DOCUMENT_EXPIRY_ALERT.getJsonValue()).isEqualTo("documentExpiryAlert");
        assertThat(NotificationCategory.RSE_UPDATE.getJsonValue()).isEqualTo("rseUpdate");
        assertThat(NotificationCategory.SYSTEM.getJsonValue()).isEqualTo("system");

        assertThat(NotificationCategory.fromValue("rseUpdate")).isEqualTo(NotificationCategory.RSE_UPDATE);
        assertThat(NotificationCategory.fromValue("RSE_UPDATE")).isEqualTo(NotificationCategory.RSE_UPDATE);
        assertThat(NotificationCategory.fromValue("DocumentExpiryAlert"))
                .isEqualTo(NotificationCategory.DOCUMENT_EXPIRY_ALERT);
        assertThatThrownBy(() -> NotificationCategory.fromValue("unknown"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
