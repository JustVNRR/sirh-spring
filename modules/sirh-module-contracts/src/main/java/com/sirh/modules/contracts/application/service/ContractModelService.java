package com.sirh.modules.contracts.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.modules.contracts.application.dto.ContractsDtos.ContractModelResponse;
import com.sirh.modules.contracts.application.dto.ContractsDtos.CreateContractModelRequest;
import com.sirh.modules.contracts.application.dto.ContractsDtos.DownloadedPdf;
import com.sirh.modules.contracts.application.dto.ContractsDtos.PreviewContractModelRequest;
import com.sirh.modules.contracts.application.dto.ContractsDtos.TemplateVariableSpec;
import com.sirh.modules.contracts.application.dto.ContractsDtos.UpdateContractModelRequest;
import com.sirh.modules.contracts.application.ports.ContractModelRepository;
import com.sirh.modules.contracts.application.ports.PdfContractGenerator;
import com.sirh.modules.contracts.domain.ContractModel;
import com.sirh.modules.contracts.domain.ContractsErrors;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class ContractModelService {

    private final ContractModelRepository modelRepository;
    private final OrganizationLookup organizationLookup;
    private final HumanResourcesLookup humanResourcesLookup;
    private final PdfContractGenerator pdfContractGenerator;

    public ContractModelService(
            ContractModelRepository modelRepository,
            OrganizationLookup organizationLookup,
            HumanResourcesLookup humanResourcesLookup,
            PdfContractGenerator pdfContractGenerator) {
        this.modelRepository = modelRepository;
        this.organizationLookup = organizationLookup;
        this.humanResourcesLookup = humanResourcesLookup;
        this.pdfContractGenerator = pdfContractGenerator;
    }

    public List<TemplateVariableSpec> listVariables() {
        return ContractTemplateContextBuilder.variableCatalog();
    }

    @Transactional(readOnly = true)
    public PagedResult<ContractModelResponse> list(
            UUID companyId, UUID contractTypeId, Boolean active, String search, PagedRequest pagedRequest) {
        String searchLower = (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);
        List<ContractModelResponse> filtered = modelRepository.findAll().stream()
                .filter(m -> companyId == null || companyId.equals(m.getCompanyId()))
                .filter(m -> contractTypeId == null || contractTypeId.equals(m.getContractTypeId()))
                .filter(m -> active == null || m.isActive() == active)
                .filter(m -> searchLower == null
                        || m.getName().toLowerCase(Locale.ROOT).contains(searchLower)
                        || (m.getDescription() != null
                                && m.getDescription().toLowerCase(Locale.ROOT).contains(searchLower)))
                .sorted(Comparator.comparing(ContractModel::getName, String.CASE_INSENSITIVE_ORDER))
                .map(ContractModelService::toResponse)
                .toList();

        int total = filtered.size();
        int fromIndex = Math.min(pagedRequest.zeroBasedPage() * pagedRequest.pageSize(), total);
        int toIndex = Math.min(fromIndex + pagedRequest.pageSize(), total);
        return PagedResult.of(filtered.subList(fromIndex, toIndex), pagedRequest.page(), pagedRequest.pageSize(), total);
    }

    @Transactional(readOnly = true)
    public ContractModelResponse getById(UUID id) {
        ContractModel model = modelRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(ContractsErrors.modelNotFound(id)));
        return toResponse(model);
    }

    @Transactional
    public ContractModelResponse create(CreateContractModelRequest request) {
        validateReferences(request.companyId(), request.contractTypeId());
        pdfContractGenerator.validateTemplateSyntax(request.templateContent());

        String slug = generateUniqueSlug(request.name());
        ContractModel model = ContractModel.create(
                request.companyId(),
                request.contractTypeId(),
                request.name(),
                slug,
                request.description(),
                request.templateContent(),
                request.active() == null || request.active());

        return toResponse(modelRepository.save(model));
    }

    @Transactional
    public ContractModelResponse update(UUID id, UpdateContractModelRequest request) {
        ContractModel model = modelRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(ContractsErrors.modelNotFound(id)));

        if (!model.getRowVersion().equals(request.rowVersion())) {
            throw new DomainException(ContractsErrors.concurrencyConflict("contract model"));
        }

        validateReferences(request.companyId(), request.contractTypeId());
        pdfContractGenerator.validateTemplateSyntax(request.templateContent());

        model.update(
                request.companyId(),
                request.contractTypeId(),
                request.name(),
                request.description(),
                request.templateContent(),
                request.active());

        return toResponse(modelRepository.save(model));
    }

    @Transactional
    public void delete(UUID id) {
        if (modelRepository.findById(id).isEmpty()) {
            throw new DomainException(ContractsErrors.modelNotFound(id));
        }
        modelRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public DownloadedPdf preview(UUID id, PreviewContractModelRequest request) {
        ContractModel model = modelRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(ContractsErrors.modelNotFound(id)));

        OrganizationLookup.CompanySummary company =
                organizationLookup.findCompanyById(model.getCompanyId()).orElse(null);
        OrganizationLookup.ContractTypeSummary contractType =
                organizationLookup.findContractTypeById(model.getContractTypeId()).orElse(null);

        Map<String, Object> variables;
        String headerName = company != null ? company.name() : "SIRH";

        if (request != null && request.positionId() != null) {
            HumanResourcesLookup.PositionDetailSummary position = humanResourcesLookup
                    .findPositionById(request.positionId())
                    .orElseThrow(() -> new DomainException(ContractsErrors.positionNotFound(request.positionId())));
            HumanResourcesLookup.EmployeeContractProfile employee = humanResourcesLookup
                    .findEmployeeContractProfile(position.employeeId())
                    .orElseThrow(() -> new DomainException(ContractsErrors.employeeNotFound(position.employeeId())));
            OrganizationLookup.CompanySummary posCompany = organizationLookup
                    .findCompanyById(position.companyId())
                    .orElse(company);
            OrganizationLookup.LocationSummary location =
                    organizationLookup.findLocationById(position.locationId()).orElse(null);
            OrganizationLookup.ContractTypeSummary posType = organizationLookup
                    .findContractTypeById(position.contractTypeId())
                    .orElse(contractType);
            if (posCompany != null) {
                headerName = posCompany.name();
            }
            variables = ContractTemplateContextBuilder.buildFromRealData(
                    employee, posCompany != null ? posCompany : company, position, location, posType);
        } else {
            variables = ContractTemplateContextBuilder.buildSamplePreview(company, contractType);
        }

        byte[] pdfBytes =
                pdfContractGenerator.renderPdf(model.getName(), headerName, model.getTemplateContent(), variables);
        return new DownloadedPdf(model.getSlug() + "-preview.pdf", pdfBytes);
    }

    private void validateReferences(UUID companyId, UUID contractTypeId) {
        if (organizationLookup.findCompanyById(companyId).isEmpty()) {
            throw new DomainException(ContractsErrors.companyNotFound(companyId));
        }
        if (organizationLookup.findContractTypeById(contractTypeId).isEmpty()) {
            throw new DomainException(ContractsErrors.contractTypeNotFound(contractTypeId));
        }
    }

    private String generateUniqueSlug(String name) {
        String base = SlugGenerator.toSlug(name);
        if (base.isEmpty()) {
            base = "contract-model";
        }
        String candidate = base;
        int suffix = 2;
        while (modelRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private static ContractModelResponse toResponse(ContractModel m) {
        return new ContractModelResponse(
                m.getId(),
                m.getCompanyId(),
                m.getContractTypeId(),
                m.getName(),
                m.getSlug(),
                m.getDescription(),
                m.getTemplateContent(),
                m.isActive(),
                m.getCreatedAtUtc(),
                m.getUpdatedAtUtc(),
                m.getRowVersion());
    }
}
