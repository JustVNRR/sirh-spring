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
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeSummary;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService.UserRecipient;
import com.sirh.buildingblocks.application.ports.NotificationCategories;
import com.sirh.buildingblocks.application.ports.NotificationEventTypes;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishEventNotificationRequest;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishNotificationItem;
import com.sirh.modules.notifications.application.dto.NotificationDtos.EmailRetryRunSummary;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationEmailStatus;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.transaction.support.TransactionOperations;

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

    @Test
    @SuppressWarnings("unchecked")
    void publishEventDeduplicatesSubjectAndRoleAndSupportsEmailOnlyPolicies() {
        NotificationRepository notifRepo = mock(NotificationRepository.class);
        NotificationPolicyRepository policyRepo = mock(NotificationPolicyRepository.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);
        IdentityUserProvisioningService identity = mock(IdentityUserProvisioningService.class);
        EmailService emailService = mock(EmailService.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-10T08:00:00Z"), ZoneOffset.UTC);

        UUID subjectEmpId = UUID.randomUUID();
        UUID hrEmpId = UUID.randomUUID();

        NotificationPolicy emailOnlyPolicy = NotificationPolicy.create(
                NotificationEventTypes.RQTH_EXPIRY_ALERT,
                NotificationCategory.DOCUMENT_EXPIRY_ALERT,
                "RQTH",
                true,
                false,
                true,
                List.of(30),
                true,
                List.of("HR"),
                true,
                true);
        NotificationPolicy disabledPolicy = NotificationPolicy.create(
                NotificationEventTypes.MEDICAL_VISIT_REMINDER,
                NotificationCategory.MEDICAL_VISIT_REMINDER,
                "Visite",
                false,
                true,
                true,
                List.of(5),
                true,
                List.of(),
                true,
                true);

        when(policyRepo.findAll()).thenReturn(List.of(emailOnlyPolicy, disabledPolicy));
        when(hrLookup.findEmployeeById(subjectEmpId))
                .thenReturn(Optional.of(new EmployeeSummary(
                        subjectEmpId, UUID.randomUUID(), "Camille", "Dubois", "camille@nova.fr", true)));
        when(hrLookup.findEmployeeById(hrEmpId))
                .thenReturn(Optional.of(
                        new EmployeeSummary(hrEmpId, UUID.randomUUID(), "Marie", "Laurent", "hr@nova.fr", true)));
        when(identity.findActiveRecipientsByRoleCodes(Set.of("HR")))
                .thenReturn(List.of(
                        new UserRecipient(UUID.randomUUID(), subjectEmpId, "camille@nova.fr"),
                        new UserRecipient(UUID.randomUUID(), hrEmpId, "hr@nova.fr")));
        when(notifRepo.saveAll(any())).thenAnswer(inv -> List.copyOf(inv.getArgument(0)));

        NotificationPublisherService publisher = new NotificationPublisherService(
                notifRepo,
                policyRepo,
                hrLookup,
                identity,
                emailService,
                fixedClock,
                TransactionOperations.withoutTransaction());

        NotificationPublishResult result = publisher.publishEventBatch(List.of(
                new PublishEventNotificationRequest(
                        NotificationEventTypes.RQTH_EXPIRY_ALERT,
                        subjectEmpId,
                        "RqthCertificate",
                        UUID.randomUUID(),
                        "Alerte RQTH",
                        "Expire dans 20j"),
                new PublishEventNotificationRequest(
                        NotificationEventTypes.MEDICAL_VISIT_REMINDER,
                        subjectEmpId,
                        "MedicalVisit",
                        UUID.randomUUID(),
                        "Disabled",
                        "Should be ignored")));

        assertThat(result.notificationsCreated()).isEqualTo(2);
        assertThat(result.emailsSent()).isEqualTo(2);
        verify(emailService, times(2)).send(any());

        ArgumentCaptor<Collection<Notification>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(notifRepo, times(2)).saveAll(captor.capture());
        List<Notification> persisted = List.copyOf(captor.getAllValues().get(0));
        assertThat(persisted).hasSize(2).allSatisfy(n -> assertThat(n.isVisibleInApp())
                .isFalse());
    }
}
