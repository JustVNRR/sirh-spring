package com.sirh.modules.health.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort.ExpiringDocumentItem;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeSummary;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService.UserRecipient;
import com.sirh.buildingblocks.application.ports.NotificationCategories;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishNotificationItem;
import com.sirh.modules.health.application.dto.HealthDtos.DailyReminderSummary;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.domain.MedicalVisit;
import com.sirh.modules.health.domain.MedicalVisit.StoredAttachment;
import com.sirh.modules.health.domain.MedicalVisitType;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class HealthServicesTest {

    private static final byte[] PDF_BYTES = "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII);

    @Test
    void medicalVisitEnforcesMedicalSecrecyAgainstManagerAndRequiresConvocation() {
        MedicalVisitRepository repo = mock(MedicalVisitRepository.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);

        MedicalVisitService service = new MedicalVisitService(repo, hrLookup, storage, validator);

        UUID employeeId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        when(hrLookup.findEmployeeById(employeeId))
                .thenReturn(Optional.of(new EmployeeSummary(
                        employeeId, UUID.randomUUID(), "Camille", "Dubois", "cdubois@nova.fr", true)));

        // Missing convocation -> 400 validation error
        assertThatThrownBy(() -> service.create(
                        employeeId,
                        MedicalVisitType.PERIODIC,
                        Instant.parse("2026-12-05T09:00:00Z"),
                        "Paris 8e",
                        "Dr. Martin",
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("convocation");

        // Stored visit cannot be read by manager (even direct manager!)
        StoredAttachment conv = new StoredAttachment("k1", "convocation.pdf", "application/pdf", 16L, "a".repeat(64));
        MedicalVisit visit = MedicalVisit.create(
                employeeId,
                MedicalVisitType.PERIODIC,
                Instant.parse("2026-12-05T09:00:00Z"),
                "Paris 8e",
                "Dr. Martin",
                false,
                null,
                null,
                conv,
                null);
        when(repo.findById(visit.getId())).thenReturn(Optional.of(visit));

        CurrentUser managerActor = new CurrentUser(
                UUID.randomUUID(), managerId, "manager@nova.fr", Set.of("MANAGER"), Set.of("medical-visits:read:self"));
        assertThatThrownBy(() -> service.getById(managerActor, visit.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Medical secrecy");

        // Self employee can read their own visit
        CurrentUser selfActor = new CurrentUser(
                UUID.randomUUID(),
                employeeId,
                "cdubois@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("medical-visits:read:self"));
        assertThat(service.getById(selfActor, visit.getId()).id()).isEqualTo(visit.getId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void dailyReminderJobDispatchesVisitAndDocumentExpiryAlertsViaPublisherInParisTime() {
        MedicalVisitRepository visitRepo = mock(MedicalVisitRepository.class);
        NotificationPublisher publisher = mock(NotificationPublisher.class);
        ExpiringDocumentsPort expiringPort = mock(ExpiringDocumentsPort.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);
        IdentityUserProvisioningService identity = mock(IdentityUserProvisioningService.class);

        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T03:00:00Z"), ZoneOffset.UTC); // 04:00 Europe/Paris
        DailyRegulatoryReminderService reminderService =
                new DailyRegulatoryReminderService(visitRepo, publisher, expiringPort, hrLookup, identity, fixedClock);

        UUID empId = UUID.randomUUID();
        UUID hrEmpId = UUID.randomUUID();
        UUID rqthDocId = UUID.randomUUID();
        UUID permitDocId = UUID.randomUUID();

        StoredAttachment conv = new StoredAttachment("k1", "conv.pdf", "application/pdf", 16L, "b".repeat(64));
        // 10:00 UTC in December = 11:00 Europe/Paris
        MedicalVisit upcomingVisit = MedicalVisit.create(
                empId,
                MedicalVisitType.PERIODIC,
                Instant.parse("2026-12-03T10:00:00Z"),
                "Paris",
                "Dr. House",
                false,
                null,
                null,
                conv,
                null);

        when(visitRepo.findUpcomingUnreminded(any(), any())).thenReturn(List.of(upcomingVisit));
        when(visitRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(publisher.publishBatch(any())).thenAnswer(inv -> {
            Collection<PublishNotificationItem> items = inv.getArgument(0);
            return new NotificationPublishResult(items.size(), items.size());
        });
        when(hrLookup.findEmployeeById(empId))
                .thenReturn(Optional.of(
                        new EmployeeSummary(empId, UUID.randomUUID(), "Camille", "Dubois", "cdubois@nova.fr", true)));
        when(identity.findActiveRecipientsByRoleCodes(any()))
                .thenReturn(List.of(new UserRecipient(UUID.randomUUID(), hrEmpId, "admin.rh@nova-conseil.fr")));

        // RQTH expiring in 20 days (triggers J-30) + Resident Permit expiring in 5 days (triggers J-7)
        when(expiringPort.findExpiringDocuments(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(
                        new ExpiringDocumentItem(
                                rqthDocId,
                                empId,
                                "RQTH_CERTIFICATE",
                                "RQTH 2026",
                                LocalDate.of(2026, 12, 21),
                                null,
                                null),
                        new ExpiringDocumentItem(
                                permitDocId,
                                empId,
                                "RESIDENT_PERMIT",
                                "Titre Séjour",
                                LocalDate.of(2026, 12, 6),
                                Instant.parse("2026-11-10T03:00:00Z"),
                                null)));

        DailyReminderSummary summary = reminderService.runDailyChecks();

        assertThat(summary.medicalVisitRemindersSent()).isEqualTo(1);
        assertThat(summary.document30DayRemindersSent()).isEqualTo(1);
        assertThat(summary.document7DayRemindersSent()).isEqualTo(1);
        assertThat(summary.notificationsCreated()).isEqualTo(5);
        assertThat(summary.emailsSent()).isEqualTo(5);
        assertThat(upcomingVisit.getReminderSentAtUtc()).isEqualTo(fixedClock.instant());
        verify(expiringPort).markExpiryReminder30Sent(eq(rqthDocId), eq(fixedClock.instant()));
        verify(expiringPort).markExpiryReminder7Sent(eq(permitDocId), eq(fixedClock.instant()));

        ArgumentCaptor<Collection<PublishNotificationItem>> batchCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(publisher).publishBatch(batchCaptor.capture());
        List<PublishNotificationItem> published = List.copyOf(batchCaptor.getValue());
        assertThat(published).hasSize(5);

        PublishNotificationItem visitNotification = published.stream()
                .filter(i -> NotificationCategories.MEDICAL_VISIT_REMINDER.equals(i.category()))
                .findFirst()
                .orElseThrow();
        assertThat(visitNotification.referenceEntity()).isEqualTo("MedicalVisit");
        assertThat(visitNotification.content()).contains("03/12/2026 à 11:00").doesNotContain("UTC");

        // Verify storage/validator constants kept clean
        assertThat(PDF_BYTES.length).isGreaterThan(0);
        assertThat(StorageScope.EMPLOYEE_SENSITIVE.isEncrypted()).isTrue();
        assertThat(new StoredFileMetadata(
                                "k",
                                StorageScope.EMPLOYEE_SENSITIVE,
                                "a.pdf",
                                "application/pdf",
                                10L,
                                true,
                                "a".repeat(64))
                        .sizeBytes())
                .isEqualTo(10L);
    }
}
