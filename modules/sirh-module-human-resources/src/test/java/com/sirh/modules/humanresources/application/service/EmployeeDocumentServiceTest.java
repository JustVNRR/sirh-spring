package com.sirh.modules.humanresources.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.domain.ErrorType;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.CreateEmployeeDocumentCommand;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.EmployeeDocumentResponse;
import com.sirh.modules.humanresources.application.ports.EmployeeDocumentRepository;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.EmployeeDocument;
import com.sirh.modules.humanresources.domain.EmployeeDocumentCategory;
import com.sirh.modules.humanresources.domain.EmployeeDocumentType;
import com.sirh.modules.humanresources.domain.Position;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmployeeDocumentServiceTest {

    @Test
    void sensitiveDocumentsAreHiddenFromSelfAndManagerAndForbiddenOnDirectRead() {
        EmployeeDocumentRepository docRepo = mock(EmployeeDocumentRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        PositionRepository posRepo = mock(PositionRepository.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);

        UUID empId = UUID.randomUUID();
        UUID mgrId = UUID.randomUUID();

        EmployeeDocument disciplinary = EmployeeDocument.create(
                empId,
                EmployeeDocumentCategory.DISCIPLINARY,
                EmployeeDocumentType.DISCIPLINARY_NOTICE,
                "Avertissement",
                null,
                "key-1",
                "warn.pdf",
                "application/pdf",
                120,
                "a".repeat(64),
                null,
                null);
        EmployeeDocument rib = EmployeeDocument.create(
                empId,
                EmployeeDocumentCategory.PERSONAL_FILE,
                EmployeeDocumentType.RIB,
                "RIB Bancaire",
                null,
                "key-2",
                "rib.pdf",
                "application/pdf",
                100,
                "b".repeat(64),
                null,
                null);
        EmployeeDocument diploma = EmployeeDocument.create(
                empId,
                EmployeeDocumentCategory.PERSONAL_FILE,
                EmployeeDocumentType.DIPLOMA,
                "Diplôme Ingénieur",
                null,
                "key-3",
                "diploma.pdf",
                "application/pdf",
                100,
                "c".repeat(64),
                null,
                null);

        when(docRepo.findAll()).thenReturn(List.of(disciplinary, rib, diploma));
        when(docRepo.findById(disciplinary.getId())).thenReturn(Optional.of(disciplinary));
        when(docRepo.findById(rib.getId())).thenReturn(Optional.of(rib));
        when(posRepo.findAllActiveOn(any()))
                .thenReturn(List.of(Position.create(
                        UUID.randomUUID(),
                        empId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        mgrId,
                        "Dev",
                        "Technique",
                        "dev",
                        LocalDate.now().minusMonths(1),
                        null,
                        null)));

        EmployeeDocumentService service = new EmployeeDocumentService(docRepo, empRepo, posRepo, storage, validator);

        // Self sees RIB + Diploma, NOT Disciplinary
        CurrentUser self = new CurrentUser(
                UUID.randomUUID(), empId, "e@nova.fr", Set.of("EMPLOYEE"), Set.of("employee-docs:read:self"));
        PagedResult<EmployeeDocumentResponse> selfList =
                service.list(empId, null, null, null, PagedRequest.of(1, 20), self);
        assertThat(selfList.items())
                .extracting(EmployeeDocumentResponse::documentType)
                .containsExactlyInAnyOrder("RIB", "DIPLOMA");

        assertThatThrownBy(() -> service.getById(disciplinary.getId(), self))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);

        // Manager sees ONLY Diploma (RIB & Disciplinary hidden + 403 on direct read)
        CurrentUser manager = new CurrentUser(
                UUID.randomUUID(), mgrId, "m@nova.fr", Set.of("MANAGER"), Set.of("employee-docs:read:team"));
        PagedResult<EmployeeDocumentResponse> mgrList =
                service.list(empId, null, null, null, PagedRequest.of(1, 20), manager);
        assertThat(mgrList.items())
                .extracting(EmployeeDocumentResponse::documentType)
                .containsExactly("DIPLOMA");

        assertThatThrownBy(() -> service.getById(rib.getId(), manager))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);
    }

    @Test
    void rqthAndResidentPermitRequireMandatorySpecializationFields() {
        EmployeeDocumentRepository docRepo = mock(EmployeeDocumentRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        PositionRepository posRepo = mock(PositionRepository.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);

        UUID empId = UUID.randomUUID();
        when(empRepo.existsById(empId)).thenReturn(true);

        EmployeeDocumentService service = new EmployeeDocumentService(docRepo, empRepo, posRepo, storage, validator);
        CurrentUser hr = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "hr@nova.fr", Set.of("HR"), Set.of("employee-docs:write:all"));

        assertThatThrownBy(() -> service.create(
                        new CreateEmployeeDocumentCommand(
                                empId,
                                "PERSONAL_FILE",
                                "RQTH_CERTIFICATE",
                                "RQTH",
                                null,
                                null,
                                "Poste ergonomique",
                                null,
                                null,
                                "rqth.pdf",
                                "%PDF-1.4".getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                        hr))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.VALIDATION);

        assertThatThrownBy(() -> service.create(
                        new CreateEmployeeDocumentCommand(
                                empId,
                                "PERSONAL_FILE",
                                "RESIDENT_PERMIT",
                                "Titre séjour",
                                null,
                                null,
                                null,
                                "  ",
                                LocalDate.now().plusYears(1),
                                "permit.pdf",
                                "%PDF-1.4".getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                        hr))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.VALIDATION);
    }
}
