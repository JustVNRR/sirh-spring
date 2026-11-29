package com.sirh.modules.contracts.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.modules.contracts.application.dto.ContractsDtos.DownloadedPdf;
import com.sirh.modules.contracts.application.dto.ContractsDtos.EmploymentContractResponse;
import com.sirh.modules.contracts.application.dto.ContractsDtos.GenerateContractRequest;
import com.sirh.modules.contracts.application.dto.ContractsDtos.ImportContractCommand;
import com.sirh.modules.contracts.application.dto.ContractsDtos.UpdateContractCommand;
import com.sirh.modules.contracts.application.ports.ContractModelRepository;
import com.sirh.modules.contracts.application.ports.EmploymentContractRepository;
import com.sirh.modules.contracts.application.ports.PdfContractGenerator;
import com.sirh.modules.contracts.domain.ContractModel;
import com.sirh.modules.contracts.domain.ContractStatus;
import com.sirh.modules.contracts.domain.ContractsErrors;
import com.sirh.modules.contracts.domain.EmploymentContract;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class EmploymentContractService {

    private static final Set<String> PDF_ONLY = Set.of("pdf");

    private final EmploymentContractRepository contractRepository;
    private final ContractModelRepository modelRepository;
    private final HumanResourcesLookup humanResourcesLookup;
    private final OrganizationLookup organizationLookup;
    private final PdfContractGenerator pdfContractGenerator;
    private final FileStorageService fileStorageService;
    private final FileValidator fileValidator;

    public EmploymentContractService(
            EmploymentContractRepository contractRepository,
            ContractModelRepository modelRepository,
            HumanResourcesLookup humanResourcesLookup,
            OrganizationLookup organizationLookup,
            PdfContractGenerator pdfContractGenerator,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        this.contractRepository = contractRepository;
        this.modelRepository = modelRepository;
        this.humanResourcesLookup = humanResourcesLookup;
        this.organizationLookup = organizationLookup;
        this.pdfContractGenerator = pdfContractGenerator;
        this.fileStorageService = fileStorageService;
        this.fileValidator = fileValidator;
    }

    @Transactional(readOnly = true)
    public PagedResult<EmploymentContractResponse> list(
            UUID employeeId,
            UUID contractTypeId,
            String statusFilter,
            String search,
            PagedRequest pagedRequest,
            CurrentUser currentUser) {
        boolean canReadAll = currentUser.hasPermission("contracts:read:all");
        boolean canReadSelf = currentUser.hasPermission("contracts:read:self");
        if (!canReadAll && !canReadSelf) {
            throw new DomainException(ContractsErrors.accessDenied());
        }

        UUID effectiveEmployeeId = canReadAll ? employeeId : currentUser.employeeId();
        ContractStatus parsedStatus = parseOptionalStatus(statusFilter);
        String searchLower =
                (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);

        List<EmploymentContractResponse> filtered = contractRepository.findAll().stream()
                .filter(c -> effectiveEmployeeId == null || effectiveEmployeeId.equals(c.getEmployeeId()))
                .filter(c -> contractTypeId == null || contractTypeId.equals(c.getContractTypeId()))
                .filter(c -> parsedStatus == null || parsedStatus == c.getStatus())
                .filter(c -> searchLower == null
                        || c.getTitle().toLowerCase(Locale.ROOT).contains(searchLower)
                        || c.getOriginalFileName().toLowerCase(Locale.ROOT).contains(searchLower))
                .sorted(Comparator.comparing(
                        EmploymentContract::getCreatedAtUtc, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(EmploymentContractService::toResponse)
                .toList();

        int total = filtered.size();
        int fromIndex = Math.min(pagedRequest.zeroBasedPage() * pagedRequest.pageSize(), total);
        int toIndex = Math.min(fromIndex + pagedRequest.pageSize(), total);
        return PagedResult.of(
                filtered.subList(fromIndex, toIndex), pagedRequest.page(), pagedRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public EmploymentContractResponse getByPositionId(UUID positionId, CurrentUser currentUser) {
        EmploymentContract contract = contractRepository
                .findByPositionId(positionId)
                .orElseThrow(() -> new DomainException(ContractsErrors.contractNotFoundForPosition(positionId)));
        enforceContractRead(contract, currentUser);
        return toResponse(contract);
    }

    @Transactional(readOnly = true)
    public DownloadedPdf downloadFile(UUID contractId, CurrentUser currentUser) {
        EmploymentContract contract = contractRepository
                .findById(contractId)
                .orElseThrow(() -> new DomainException(ContractsErrors.contractNotFound(contractId)));
        enforceContractRead(contract, currentUser);
        byte[] pdfBytes = fileStorageService.retrieve(StorageScope.EMPLOYEE_SENSITIVE, contract.getStorageKey());
        return new DownloadedPdf(contract.getOriginalFileName(), pdfBytes);
    }

    @Transactional
    public EmploymentContractResponse generate(GenerateContractRequest request) {
        ContractModel model = modelRepository
                .findById(request.contractModelId())
                .orElseThrow(() -> new DomainException(ContractsErrors.modelNotFound(request.contractModelId())));

        HumanResourcesLookup.PositionDetailSummary position = humanResourcesLookup
                .findPositionById(request.positionId())
                .orElseThrow(() -> new DomainException(ContractsErrors.positionNotFound(request.positionId())));

        if (contractRepository.existsByPositionId(position.positionId())) {
            throw new DomainException(ContractsErrors.contractAlreadyExistsForPosition(position.positionId()));
        }

        HumanResourcesLookup.EmployeeContractProfile employee = humanResourcesLookup
                .findEmployeeContractProfile(position.employeeId())
                .orElseThrow(() -> new DomainException(ContractsErrors.employeeNotFound(position.employeeId())));

        OrganizationLookup.CompanySummary company = organizationLookup
                .findCompanyById(position.companyId())
                .orElseThrow(() -> new DomainException(ContractsErrors.companyNotFound(position.companyId())));
        OrganizationLookup.LocationSummary location =
                organizationLookup.findLocationById(position.locationId()).orElse(null);
        OrganizationLookup.ContractTypeSummary contractType = organizationLookup
                .findContractTypeById(position.contractTypeId())
                .orElse(null);

        String title = (request.title() == null || request.title().isBlank())
                ? model.getName() + " - " + employee.firstName() + " " + employee.lastName()
                : request.title().trim();

        Map<String, Object> variables =
                ContractTemplateContextBuilder.buildFromRealData(employee, company, position, location, contractType);
        byte[] pdfBytes = pdfContractGenerator.renderPdf(title, company.name(), model.getTemplateContent(), variables);

        String fileName = SlugGenerator.toSlug(title);
        if (fileName.isEmpty()) {
            fileName = "contract";
        }
        String pdfFileName = fileName + ".pdf";

        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.EMPLOYEE_SENSITIVE,
                "contracts/" + position.employeeId(),
                pdfFileName,
                "application/pdf",
                pdfBytes);

        EmploymentContract contract = EmploymentContract.create(
                position.positionId(),
                position.employeeId(),
                position.contractTypeId(),
                model.getId(),
                title,
                ContractStatus.DRAFT,
                null,
                stored.storageKey(),
                pdfFileName,
                "application/pdf",
                stored.sizeBytes(),
                stored.sha256Hash(),
                true);

        return toResponse(contractRepository.save(contract));
    }

    @Transactional
    public EmploymentContractResponse importContract(ImportContractCommand cmd) {
        if (cmd.positionId() == null) {
            throw new DomainException(ContractsErrors.validationError("positionId is required."));
        }
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new DomainException(ContractsErrors.validationError("title is required."));
        }
        if (cmd.fileBytes() == null || cmd.fileBytes().length == 0) {
            throw new DomainException(ContractsErrors.validationError("PDF file is required."));
        }

        HumanResourcesLookup.PositionDetailSummary position = humanResourcesLookup
                .findPositionById(cmd.positionId())
                .orElseThrow(() -> new DomainException(ContractsErrors.positionNotFound(cmd.positionId())));

        if (contractRepository.existsByPositionId(position.positionId())) {
            throw new DomainException(ContractsErrors.contractAlreadyExistsForPosition(position.positionId()));
        }

        ContractStatus status = cmd.status() == null || cmd.status().isBlank()
                ? ContractStatus.DRAFT
                : parseRequiredStatus(cmd.status());

        FileValidator.ValidatedFile validated =
                fileValidator.validate(cmd.originalFileName(), cmd.fileBytes(), PDF_ONLY);

        StoredFileMetadata stored = fileStorageService.store(
                StorageScope.EMPLOYEE_SENSITIVE,
                "contracts/" + position.employeeId(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                cmd.fileBytes());

        EmploymentContract contract = EmploymentContract.create(
                position.positionId(),
                position.employeeId(),
                position.contractTypeId(),
                null,
                cmd.title(),
                status,
                cmd.signedAt(),
                stored.storageKey(),
                validated.sanitizedFileName(),
                validated.detectedMimeType(),
                stored.sizeBytes(),
                stored.sha256Hash(),
                false);

        return toResponse(contractRepository.save(contract));
    }

    @Transactional
    public EmploymentContractResponse update(UUID contractId, UpdateContractCommand cmd) {
        EmploymentContract contract = contractRepository
                .findById(contractId)
                .orElseThrow(() -> new DomainException(ContractsErrors.contractNotFound(contractId)));

        if (cmd.rowVersion() == null || !contract.getRowVersion().equals(cmd.rowVersion())) {
            throw new DomainException(ContractsErrors.concurrencyConflict("employment contract"));
        }
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new DomainException(ContractsErrors.validationError("title is required."));
        }
        ContractStatus status = parseRequiredStatus(cmd.status());

        String oldStorageKey = null;
        if (cmd.fileBytes() != null && cmd.fileBytes().length > 0) {
            FileValidator.ValidatedFile validated =
                    fileValidator.validate(cmd.originalFileName(), cmd.fileBytes(), PDF_ONLY);
            StoredFileMetadata stored = fileStorageService.store(
                    StorageScope.EMPLOYEE_SENSITIVE,
                    "contracts/" + contract.getEmployeeId(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    cmd.fileBytes());
            oldStorageKey = contract.getStorageKey();
            contract.replaceFile(
                    stored.storageKey(),
                    validated.sanitizedFileName(),
                    validated.detectedMimeType(),
                    stored.sizeBytes(),
                    stored.sha256Hash());
        }

        contract.updateDetails(cmd.title(), status, cmd.signedAt());
        EmploymentContract saved = contractRepository.save(contract);

        if (oldStorageKey != null) {
            fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, oldStorageKey);
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID contractId) {
        EmploymentContract contract = contractRepository
                .findById(contractId)
                .orElseThrow(() -> new DomainException(ContractsErrors.contractNotFound(contractId)));
        String storageKey = contract.getStorageKey();
        contractRepository.deleteById(contractId);
        fileStorageService.delete(StorageScope.EMPLOYEE_SENSITIVE, storageKey);
    }

    private static void enforceContractRead(EmploymentContract contract, CurrentUser user) {
        if (user.hasPermission("contracts:read:all")) {
            return;
        }
        boolean isSelf = user.employeeId() != null && user.employeeId().equals(contract.getEmployeeId());
        if (isSelf && user.hasPermission("contracts:read:self")) {
            return;
        }
        throw new DomainException(ContractsErrors.accessDenied());
    }

    private static ContractStatus parseRequiredStatus(String raw) {
        try {
            return ContractStatus.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(ContractsErrors.validationError(ex.getMessage()));
        }
    }

    private static ContractStatus parseOptionalStatus(String raw) {
        return (raw == null || raw.isBlank()) ? null : parseRequiredStatus(raw);
    }

    private static EmploymentContractResponse toResponse(EmploymentContract c) {
        return new EmploymentContractResponse(
                c.getId(),
                c.getPositionId(),
                c.getEmployeeId(),
                c.getContractTypeId(),
                c.getContractModelId(),
                c.getTitle(),
                c.getStatus().name(),
                c.getSignedAt(),
                c.getOriginalFileName(),
                c.getContentType(),
                c.getSizeBytes(),
                c.getSha256Hash(),
                c.isGenerated(),
                c.getCreatedAtUtc(),
                c.getUpdatedAtUtc(),
                c.getRowVersion());
    }
}
