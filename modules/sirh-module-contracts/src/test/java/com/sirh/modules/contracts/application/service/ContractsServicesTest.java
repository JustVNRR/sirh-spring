package com.sirh.modules.contracts.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.domain.ErrorType;
import com.sirh.modules.contracts.application.dto.ContractsDtos.GenerateContractRequest;
import com.sirh.modules.contracts.application.ports.ContractModelRepository;
import com.sirh.modules.contracts.application.ports.EmploymentContractRepository;
import com.sirh.modules.contracts.application.ports.JobSheetRepository;
import com.sirh.modules.contracts.domain.ContractModel;
import com.sirh.modules.contracts.domain.ContractStatus;
import com.sirh.modules.contracts.domain.EmploymentContract;
import com.sirh.modules.contracts.domain.JobSheet;
import com.sirh.modules.contracts.infrastructure.pdf.PebbleCommonMarkPdfContractGenerator;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ContractsServicesTest {

    @Test
    void nativePdfGeneratorRendersValidPdfBytesAndRejectsInvalidOrForbiddenTemplates() {
        PebbleCommonMarkPdfContractGenerator generator = new PebbleCommonMarkPdfContractGenerator();

        String validTemplate = """
                # Contrat de Travail ({{ position.contract_type }})

                Entre **{{ company.name }}** (SIRET {{ company.siret }}) et **{{ employee.full_name }}**.

                {% if position.annual_gross_salary %}
                Rémunération brute annuelle : {{ position.annual_gross_salary }} EUR.
                {% endif %}
                """;
        Map<String, Object> ctx = ContractTemplateContextBuilder.buildSamplePreview(null, null);
        byte[] pdf = generator.renderPdf("CDI Nova Conseil", "Nova Conseil", validTemplate, ctx);

        assertThat(pdf.length).isGreaterThan(500);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF-");

        // Invalid syntax -> 400 VALIDATION
        assertThatThrownBy(() -> generator.validateTemplateSyntax("{% if employee.full_name %} unclosed"))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.VALIDATION);

        // Forbidden include directive -> 400 VALIDATION
        assertThatThrownBy(() -> generator.validateTemplateSyntax("{% include '/etc/passwd' %}"))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.VALIDATION);
    }

    @Test
    void contractAbacForbidsManagerWhileJobSheetAbacAllowsDirectManager() {
        EmploymentContractRepository contractRepo = mock(EmploymentContractRepository.class);
        ContractModelRepository modelRepo = mock(ContractModelRepository.class);
        JobSheetRepository jobSheetRepo = mock(JobSheetRepository.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);
        OrganizationLookup orgLookup = mock(OrganizationLookup.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);

        UUID empId = UUID.randomUUID();
        UUID mgrId = UUID.randomUUID();
        UUID posId = UUID.randomUUID();

        EmploymentContract contract = EmploymentContract.create(
                posId,
                empId,
                UUID.randomUUID(),
                null,
                "Contrat CDI",
                ContractStatus.SIGNED,
                LocalDate.now(),
                "k-contract",
                "cdi.pdf",
                "application/pdf",
                1024,
                "a".repeat(64),
                true);
        JobSheet jobSheet = JobSheet.create(
                posId,
                empId,
                "Fiche Dev",
                "Missions",
                "k-sheet",
                "fiche.pdf",
                "application/pdf",
                512,
                "b".repeat(64));

        when(contractRepo.findByPositionId(posId)).thenReturn(Optional.of(contract));
        when(jobSheetRepo.findByPositionId(posId)).thenReturn(Optional.of(jobSheet));
        when(hrLookup.isDirectManagerOf(mgrId, empId)).thenReturn(true);

        EmploymentContractService contractService = new EmploymentContractService(
                contractRepo,
                modelRepo,
                hrLookup,
                orgLookup,
                new PebbleCommonMarkPdfContractGenerator(),
                storage,
                validator);
        JobSheetService jobSheetService = new JobSheetService(jobSheetRepo, hrLookup, storage, validator);

        CurrentUser manager = new CurrentUser(
                UUID.randomUUID(),
                mgrId,
                "mgr@nova.fr",
                Set.of("MANAGER"),
                Set.of("contracts:read:self", "jobsheets:read:team"));

        // Manager CANNOT read subordinate's employment contract (403)
        assertThatThrownBy(() -> contractService.getByPositionId(posId, manager))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);

        // Manager CAN read subordinate's job sheet (200)
        assertThat(jobSheetService.getByPositionId(posId, manager).title()).isEqualTo("Fiche Dev");
    }

    @Test
    void generateContractReturns409WhenPositionAlreadyHasContract() {
        EmploymentContractRepository contractRepo = mock(EmploymentContractRepository.class);
        ContractModelRepository modelRepo = mock(ContractModelRepository.class);
        HumanResourcesLookup hrLookup = mock(HumanResourcesLookup.class);
        OrganizationLookup orgLookup = mock(OrganizationLookup.class);
        FileStorageService storage = mock(FileStorageService.class);
        FileValidator validator = mock(FileValidator.class);

        UUID modelId = UUID.randomUUID();
        UUID posId = UUID.randomUUID();

        ContractModel model = ContractModel.create(
                UUID.randomUUID(), UUID.randomUUID(), "Modèle CDI", "modele-cdi", null, "# CDI", true);
        when(modelRepo.findById(modelId)).thenReturn(Optional.of(model));
        when(hrLookup.findPositionById(posId))
                .thenReturn(Optional.of(new HumanResourcesLookup.PositionDetailSummary(
                        posId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null,
                        "Dev",
                        "Technique",
                        LocalDate.now(),
                        null,
                        null)));
        when(contractRepo.existsByPositionId(posId)).thenReturn(true);

        EmploymentContractService service = new EmploymentContractService(
                contractRepo,
                modelRepo,
                hrLookup,
                orgLookup,
                new PebbleCommonMarkPdfContractGenerator(),
                storage,
                validator);

        assertThatThrownBy(() -> service.generate(new GenerateContractRequest(modelId, posId, "CDI")))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.CONFLICT);
    }
}
