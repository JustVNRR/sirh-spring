package com.sirh.modules.health.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import com.sirh.buildingblocks.application.ports.NotificationEventTypes;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup.NotificationPolicySnapshot;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup.ReminderDispatchKey;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishEventNotificationRequest;
import com.sirh.modules.health.application.dto.HealthDtos.ReminderRunSummary;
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
    void dailyReminderJobUsesDynamicPolicyThresholdsAndDispatchDeduplication() {
        MedicalVisitRepository visitRepo = mock(MedicalVisitRepository.class);
        NotificationPublisher publisher = mock(NotificationPublisher.class);
        NotificationPolicyLookup policyLookup = mock(NotificationPolicyLookup.class);
        ExpiringDocumentsPort expiringPort = mock(ExpiringDocumentsPort.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);

        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T03:00:00Z"), ZoneOffset.UTC); // 04:00 Europe/Paris
        DailyRegulatoryReminderService reminderService = new DailyRegulatoryReminderService(
                visitRepo, publisher, policyLookup, expiringPort, hrLookup, fixedClock);

        when(policyLookup.findPolicy(NotificationEventTypes.MEDICAL_VISIT_REMINDER))
                .thenReturn(Optional.of(new NotificationPolicySnapshot(
                        NotificationEventTypes.MEDICAL_VISIT_REMINDER, true, true, true, List.of(5), true, List.of())));
        when(policyLookup.findPolicy(NotificationEventTypes.RQTH_EXPIRY_ALERT))
                .thenReturn(Optional.of(new NotificationPolicySnapshot(
                        NotificationEventTypes.RQTH_EXPIRY_ALERT,
                        true,
                        true,
                        true,
                        List.of(60, 14),
                        true,
                        List.of("HR"))));
        when(policyLookup.findPolicy(NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT))
                .thenReturn(Optional.of(new NotificationPolicySnapshot(
                        NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                        true,
                        true,
                        true,
                        List.of(30, 7),
                        true,
                        List.of("HR"))));

        UUID empId = UUID.randomUUID();
        UUID rqthDocId = UUID.randomUUID();
        UUID permitDocId = UUID.randomUUID();

        StoredAttachment conv = new StoredAttachment("k1", "conv.pdf", "application/pdf", 16L, "b".repeat(64));
        MedicalVisit upcomingVisit = MedicalVisit.create(
                empId,
                MedicalVisitType.PERIODIC,
                Instant.parse("2026-12-03T10:00:00Z"), // 11:00 Europe/Paris
                "Paris",
                "Dr. House",
                false,
                null,
                null,
                conv,
                null);

        when(visitRepo.findUpcomingOpenVisits(any(), any())).thenReturn(List.of(upcomingVisit));
        when(visitRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(hrLookup.findEmployeeById(empId))
                .thenReturn(Optional.of(
                        new EmployeeSummary(empId, UUID.randomUUID(), "Camille", "Dubois", "cdubois@nova.fr", true)));

        // RQTH expiring in 40 days -> matches threshold 60; Permit expiring in 5 days -> smallest threshold 7
        LocalDate rqthExpiry = LocalDate.of(2027, 1, 10);
        LocalDate permitExpiry = LocalDate.of(2026, 12, 6);
        when(expiringPort.findExpiringDocuments(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 30)))
                .thenReturn(List.of(
                        new ExpiringDocumentItem(
                                rqthDocId, empId, "RQTH_CERTIFICATE", "RQTH 2027", rqthExpiry, null, null),
                        new ExpiringDocumentItem(
                                permitDocId, empId, "RESIDENT_PERMIT", "Titre Séjour", permitExpiry, null, null)));

        // Simulate permit already dispatched for threshold 7 -> skipped
        ReminderDispatchKey alreadySentPermitKey = new ReminderDispatchKey(
                NotificationEventTypes.RESIDENT_PERMIT_EXPIRY_ALERT,
                "ResidentPermit",
                permitDocId,
                7,
                permitExpiry.atStartOfDay(ZoneOffset.UTC).toInstant());
        when(policyLookup.findExistingDispatches(any())).thenReturn(Set.of(alreadySentPermitKey));
        when(publisher.publishEventBatch(any())).thenReturn(new NotificationPublishResult(3, 3));

        ReminderRunSummary summary = reminderService.runDailyChecks();

        assertThat(summary.medicalVisitRemindersSent()).isEqualTo(1);
        assertThat(summary.documentExpiryAlertsSent()).isEqualTo(1);
        assertThat(summary.notificationsCreated()).isEqualTo(3);
        assertThat(summary.emailsSent()).isEqualTo(3);

        ArgumentCaptor<Collection<PublishEventNotificationRequest>> reqCaptor =
                ArgumentCaptor.forClass(Collection.class);
        verify(publisher).publishEventBatch(reqCaptor.capture());
        List<PublishEventNotificationRequest> published = List.copyOf(reqCaptor.getValue());
        assertThat(published).hasSize(2);

        PublishEventNotificationRequest visitReq = published.stream()
                .filter(r -> NotificationEventTypes.MEDICAL_VISIT_REMINDER.equals(r.eventType()))
                .findFirst()
                .orElseThrow();
        assertThat(visitReq.content()).contains("03/12/2026 à 11:00").doesNotContain("UTC");

        PublishEventNotificationRequest rqthReq = published.stream()
                .filter(r -> NotificationEventTypes.RQTH_EXPIRY_ALERT.equals(r.eventType()))
                .findFirst()
                .orElseThrow();
        assertThat(rqthReq.subject()).contains("(60j)");

        ArgumentCaptor<Collection<ReminderDispatchKey>> dispatchCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(policyLookup).recordDispatches(dispatchCaptor.capture(), any());
        assertThat(dispatchCaptor.getValue()).hasSize(2);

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
