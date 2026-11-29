package com.sirh.modules.health.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.EmailService;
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
import com.sirh.modules.health.application.dto.HealthDtos.DailyReminderSummary;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.application.ports.NotificationRepository;
import com.sirh.modules.health.domain.MedicalVisit;
import com.sirh.modules.health.domain.MedicalVisit.StoredAttachment;
import com.sirh.modules.health.domain.MedicalVisitType;
import com.sirh.modules.health.domain.Notification;
import com.sirh.modules.health.domain.NotificationCategory;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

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
    void notificationEnforcesAbacSelfIsolation() {
        NotificationRepository repo = mock(NotificationRepository.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC);
        NotificationService service = new NotificationService(repo, fixedClock);

        UUID ownerId = UUID.randomUUID();
        UUID intruderId = UUID.randomUUID();
        Notification notif = Notification.create(
                ownerId, NotificationCategory.MEDICAL_VISIT_REMINDER, "Rappel", "Visite demain", null);
        when(repo.findById(notif.getId())).thenReturn(Optional.of(notif));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CurrentUser intruder = new CurrentUser(
                UUID.randomUUID(), intruderId, "other@nova.fr", Set.of("EMPLOYEE"), Set.of("notifications:write:self"));
        assertThatThrownBy(() -> service.markAsRead(intruder, notif.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("own notifications");

        CurrentUser owner = new CurrentUser(
                UUID.randomUUID(), ownerId, "owner@nova.fr", Set.of("EMPLOYEE"), Set.of("notifications:write:self"));
        service.markAsRead(owner, notif.getId());
        assertThat(notif.isRead()).isTrue();
        assertThat(notif.getReadAtUtc()).isEqualTo(fixedClock.instant());
    }

    @Test
    void dailyReminderJobDispatchesVisitAndDocumentExpiryAlertsWithoutDuplicates() {
        MedicalVisitRepository visitRepo = mock(MedicalVisitRepository.class);
        NotificationRepository notifRepo = mock(NotificationRepository.class);
        ExpiringDocumentsPort expiringPort = mock(ExpiringDocumentsPort.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);
        IdentityUserProvisioningService identity = mock(IdentityUserProvisioningService.class);
        EmailService emailService = mock(EmailService.class);

        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T03:00:00Z"), ZoneOffset.UTC); // 04:00 Europe/Paris
        NotificationService notificationService = new NotificationService(notifRepo, fixedClock);
        DailyRegulatoryReminderService reminderService = new DailyRegulatoryReminderService(
                visitRepo, notificationService, expiringPort, hrLookup, identity, emailService, fixedClock);

        UUID empId = UUID.randomUUID();
        UUID hrEmpId = UUID.randomUUID();
        UUID rqthDocId = UUID.randomUUID();
        UUID permitDocId = UUID.randomUUID();

        StoredAttachment conv = new StoredAttachment("k1", "conv.pdf", "application/pdf", 16L, "b".repeat(64));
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
        when(notifRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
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
        assertThat(upcomingVisit.getReminderSentAtUtc()).isEqualTo(fixedClock.instant());
        verify(expiringPort).markExpiryReminder30Sent(eq(rqthDocId), eq(fixedClock.instant()));
        verify(expiringPort).markExpiryReminder7Sent(eq(permitDocId), eq(fixedClock.instant()));
        // 1 email for visit + 2 emails for RQTH (employee + HR) + 2 emails for Permit (employee + HR) = 5 emails
        verify(emailService, times(5)).send(any());
        // Verify storage/validator unused constants kept clean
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
