package com.sirh.modules.internallife.application.service;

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
import com.sirh.buildingblocks.application.FileValidator.ValidatedFile;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.NotificationEventTypes;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishEventNotificationRequest;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.application.ports.OrganizationLookup.ContractTypeSummary;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.CommonDocumentResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.TreatRseIdeaRequest;
import com.sirh.modules.internallife.application.ports.CommonDocumentRepository;
import com.sirh.modules.internallife.application.ports.RseIdeaRepository;
import com.sirh.modules.internallife.domain.CommonDocument;
import com.sirh.modules.internallife.domain.CommonDocumentCategory;
import com.sirh.modules.internallife.domain.RseIdea;
import com.sirh.modules.internallife.domain.RseIdeaStatus;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class InternalLifeServicesTest {

    private static final byte[] PDF_BYTES = "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII);

    @Test
    void commonDocumentEnforcesCseCategoryRestrictionAndGlobalWelcomeKitFiltering() {
        CommonDocumentRepository repo = mock(CommonDocumentRepository.class);
        OrganizationLookup org = mock(OrganizationLookup.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);

        when(validator.validate(any(), any(), any()))
                .thenReturn(new ValidatedFile("doc.pdf", "pdf", "application/pdf", PDF_BYTES.length));
        when(storage.store(any(), any(), any(), any(), any()))
                .thenReturn(new StoredFileMetadata(
                        "k1",
                        StorageScope.COMMON_PUBLIC,
                        "doc.pdf",
                        "application/pdf",
                        PDF_BYTES.length,
                        false,
                        "a".repeat(64)));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CommonDocumentService service = new CommonDocumentService(repo, org, storage, validator);

        CurrentUser cseUser = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "cse@nova.fr",
                Set.of("CSE"),
                Set.of("common-docs:read", "common-docs:write:cse"));

        // CSE user blocked from non-CSE category -> 403
        assertThatThrownBy(() -> service.create(
                        cseUser,
                        null,
                        null,
                        CommonDocumentCategory.INTERNAL_REGULATION,
                        "Règlement Intérieur",
                        null,
                        false,
                        "ri.pdf",
                        PDF_BYTES))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Insufficient permission");

        // CSE user allowed on CSE_PV -> OK
        CommonDocumentResponse cseCreated = service.create(
                cseUser,
                null,
                null,
                CommonDocumentCategory.CSE_PV,
                "PV CSE Décembre",
                null,
                false,
                "pv.pdf",
                PDF_BYTES);
        assertThat(cseCreated.category()).isEqualTo(CommonDocumentCategory.CSE_PV);

        // Welcome kit filter by contractTypeId includes global (null) + matching contractTypeId, excludes others
        UUID cdiId = UUID.randomUUID();
        UUID cddId = UUID.randomUUID();
        when(org.findContractTypeById(cdiId))
                .thenReturn(Optional.of(new ContractTypeSummary(cdiId, "CDI", "CDI", true, true)));
        CommonDocument globalKit = CommonDocument.create(
                null,
                null,
                CommonDocumentCategory.WELCOME_KIT,
                "Kit Global",
                null,
                true,
                "k1",
                "g.pdf",
                "application/pdf",
                10L,
                "a".repeat(64));
        CommonDocument cdiKit = CommonDocument.create(
                null,
                cdiId,
                CommonDocumentCategory.WELCOME_KIT,
                "Kit CDI",
                null,
                true,
                "k2",
                "cdi.pdf",
                "application/pdf",
                10L,
                "b".repeat(64));
        CommonDocument cddKit = CommonDocument.create(
                null,
                cddId,
                CommonDocumentCategory.WELCOME_KIT,
                "Kit CDD",
                null,
                true,
                "k3",
                "cdd.pdf",
                "application/pdf",
                10L,
                "c".repeat(64));
        when(repo.findAll()).thenReturn(List.of(globalKit, cdiKit, cddKit));

        PagedResult<CommonDocumentResponse> cdiResults =
                service.list(null, null, true, cdiId, false, null, PagedRequest.of(1, 20));
        assertThat(cdiResults.items())
                .extracting(CommonDocumentResponse::title)
                .containsExactlyInAnyOrder("Kit Global", "Kit CDI");
    }

    @Test
    void rseIdeaLocksAuthorEditingAfterHrTreatment() {
        RseIdeaRepository repo = mock(RseIdeaRepository.class);
        OrganizationLookup org = mock(OrganizationLookup.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);
        NotificationPublisher notificationPublisher = mock(NotificationPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

        when(notificationPublisher.publishEvent(any())).thenReturn(new NotificationPublishResult(1, 0));

        RseIdeaService service = new RseIdeaService(repo, org, storage, validator, notificationPublisher, clock);

        UUID authorEmpId = UUID.randomUUID();
        UUID otherEmpId = UUID.randomUUID();
        RseIdea idea = RseIdea.create(authorEmpId, null, "Tri sélectif", "Installer des bacs", null);
        when(repo.findById(idea.getId())).thenReturn(Optional.of(idea));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CurrentUser author = new CurrentUser(
                UUID.randomUUID(),
                authorEmpId,
                "emp@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("rse:read:self", "rse:write"));
        CurrentUser intruder = new CurrentUser(
                UUID.randomUUID(),
                otherEmpId,
                "other@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("rse:read:self", "rse:write"));
        CurrentUser hr = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "hr@nova.fr", Set.of("HR"), Set.of("rse:read:all", "rse:treat"));

        // Intruder cannot read or edit -> 403
        assertThatThrownBy(() -> service.getById(intruder, idea.getId())).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> service.updateByAuthor(intruder, idea.getId(), null, "X", "Y", 0L, null, null))
                .isInstanceOf(DomainException.class);

        // HR transitions to IN_REVIEW and notifies author
        service.treat(hr, idea.getId(), new TreatRseIdeaRequest(RseIdeaStatus.IN_REVIEW, "À l'étude"));
        assertThat(idea.getStatus()).isEqualTo(RseIdeaStatus.IN_REVIEW);
        ArgumentCaptor<PublishEventNotificationRequest> notifCaptor =
                ArgumentCaptor.forClass(PublishEventNotificationRequest.class);
        verify(notificationPublisher).publishEvent(notifCaptor.capture());
        PublishEventNotificationRequest published = notifCaptor.getValue();
        assertThat(published.eventType()).isEqualTo(NotificationEventTypes.RSE_IDEA_STATUS_CHANGED);
        assertThat(published.subjectEmployeeId()).isEqualTo(authorEmpId);
        assertThat(published.referenceEntity()).isEqualTo("RseIdea");
        assertThat(published.referenceId()).isEqualTo(idea.getId());
        assertThat(published.content()).contains("En cours d'étude").contains("À l'étude");

        // Author can no longer edit or delete once IN_REVIEW
        assertThatThrownBy(() -> service.updateByAuthor(author, idea.getId(), null, "Edit", "Desc", 0L, null, null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("SUBMITTED");
        assertThatThrownBy(() -> service.delete(author, idea.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("not authorized");
    }
}
