package com.sirh.modules.notifications.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.ports.NotificationCategories;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishNotificationItem;
import com.sirh.modules.notifications.application.dto.NotificationDtos.EmailRetryRunSummary;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationEmailStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

class NotificationPublisherAndRetryTest {

    @Test
    void publishPersistsNotificationsBeforeSendingEmailAndRecordsSmtpFailure() {
        NotificationRepository repo = mock(NotificationRepository.class);
        EmailService emailService = mock(EmailService.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-10T08:00:00Z"), ZoneOffset.UTC);

        when(repo.saveAll(any())).thenAnswer(inv -> {
            Collection<Notification> input = inv.getArgument(0);
            return List.copyOf(input);
        });
        doThrow(new IllegalStateException("SMTP connection refused"))
                .when(emailService)
                .send(any());

        NotificationPublisherService publisher = new NotificationPublisherService(repo, emailService, fixedClock);
        NotificationPublishResult result = publisher.publish(new PublishNotificationItem(
                UUID.randomUUID(),
                NotificationCategories.MEDICAL_VISIT_REMINDER,
                "MedicalVisit",
                UUID.randomUUID(),
                "Rappel visite",
                "Votre visite est demain.",
                "camille@nova.fr",
                true));

        assertThat(result.notificationsCreated()).isEqualTo(1);
        assertThat(result.emailsSent()).isZero();

        InOrder order = Mockito.inOrder(repo, emailService);
        order.verify(repo).saveAll(any());
        order.verify(emailService).send(any());
        order.verify(repo).saveAll(any());
    }

    @Test
    void retryJobProcessesFailedAndStalePendingEmailsAndUpdatesStatus() {
        NotificationRepository repo = mock(NotificationRepository.class);
        EmailService emailService = mock(EmailService.class);
        Instant now = Instant.parse("2026-12-10T09:00:00Z");
        Clock fixedClock = Clock.fixed(now, ZoneOffset.UTC);

        Notification failedNotif = Notification.create(
                UUID.randomUUID(),
                NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                "RqthCertificate",
                UUID.randomUUID(),
                "RQTH",
                "Expire bientôt",
                "camille@nova.fr",
                true);
        failedNotif.markEmailFailed("Temporary SMTP error");

        Notification stalePending = Notification.create(
                UUID.randomUUID(),
                NotificationCategory.MEDICAL_VISIT_REMINDER,
                "MedicalVisit",
                UUID.randomUUID(),
                "Visite",
                "Planifiée",
                "hr@nova.fr",
                true);

        when(repo.findEmailsForRetry(5, 50, now.minusSeconds(120))).thenReturn(List.of(failedNotif, stalePending));
        when(repo.saveAll(any())).thenAnswer(inv -> List.copyOf(inv.getArgument(0)));
        doNothing().when(emailService).send(any());

        NotificationEmailRetryService retryService =
                new NotificationEmailRetryService(repo, emailService, fixedClock, 5, 50);

        EmailRetryRunSummary summary = retryService.runRetry();

        assertThat(summary.processed()).isEqualTo(2);
        assertThat(summary.succeeded()).isEqualTo(2);
        assertThat(summary.failed()).isZero();
        assertThat(failedNotif.getEmailStatus()).isEqualTo(NotificationEmailStatus.SENT);
        assertThat(failedNotif.getEmailAttemptCount()).isEqualTo(2);
        assertThat(stalePending.getEmailStatus()).isEqualTo(NotificationEmailStatus.SENT);
        assertThat(stalePending.getEmailAttemptCount()).isEqualTo(1);
        verify(emailService, times(2)).send(any());
        verify(repo).saveAll(any());
    }

    @Test
    void retryJobDoesNotSaveWhenNoCandidatesFound() {
        NotificationRepository repo = mock(NotificationRepository.class);
        EmailService emailService = mock(EmailService.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC);

        when(repo.findEmailsForRetry(5, 50, fixedClock.instant().minusSeconds(120)))
                .thenReturn(List.of());

        NotificationEmailRetryService retryService =
                new NotificationEmailRetryService(repo, emailService, fixedClock, 5, 50);
        EmailRetryRunSummary summary = retryService.runRetry();

        assertThat(summary.processed()).isZero();
        verify(emailService, never()).send(any());
        verify(repo, never()).saveAll(any());
    }
}
