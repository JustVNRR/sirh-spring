package com.sirh.modules.organization.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.ports.ContractTypeReferenceChecker;
import com.sirh.modules.organization.application.dto.OrganizationDtos.ContractTypeResponse;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateContractTypeRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateContractTypeRequest;
import com.sirh.modules.organization.application.ports.ContractTypeRepository;
import com.sirh.modules.organization.domain.ContractType;
import com.sirh.modules.organization.domain.OrganizationErrors;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class ContractTypeService {

    private final ContractTypeRepository contractTypeRepository;
    private final List<ContractTypeReferenceChecker> referenceCheckers;

    public ContractTypeService(
            ContractTypeRepository contractTypeRepository,
            List<ContractTypeReferenceChecker> referenceCheckers) {
        this.contractTypeRepository = contractTypeRepository;
        this.referenceCheckers = referenceCheckers == null ? List.of() : List.copyOf(referenceCheckers);
    }

    @Transactional(readOnly = true)
    public PagedResult<ContractTypeResponse> list(String search, Boolean active, PagedRequest pagedRequest) {
        PagedResult<ContractType> page = contractTypeRepository.findPaged(search, active, pagedRequest);
        return PagedResult.of(
                page.items().stream().map(ContractTypeService::toResponse).toList(),
                page.page(),
                page.pageSize(),
                page.totalCount());
    }

    @Transactional(readOnly = true)
    public ContractTypeResponse getById(UUID id) {
        ContractType type = contractTypeRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.contractTypeNotFound()));
        return toResponse(type);
    }

    @Transactional
    public ContractTypeResponse create(CreateContractTypeRequest request) {
        String normalizedCode = ContractType.normalizeCode(request.code());
        if (contractTypeRepository.existsByCode(normalizedCode)) {
            throw new DomainException(OrganizationErrors.duplicateContractTypeCode());
        }
        ContractType type = ContractType.createCustom(
                normalizedCode, request.label(), request.active() == null || request.active());
        return toResponse(contractTypeRepository.save(type));
    }

    @Transactional
    public ContractTypeResponse update(UUID id, UpdateContractTypeRequest request) {
        ContractType type = contractTypeRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.contractTypeNotFound()));

        if (!type.getRowVersion().equals(request.rowVersion().trim())) {
            throw new DomainException(OrganizationErrors.concurrencyConflict());
        }

        String normalizedCode = ContractType.normalizeCode(request.code());
        if (type.isSystem() && !type.getCode().equals(normalizedCode)) {
            throw new DomainException(OrganizationErrors.systemContractTypeCodeImmutable());
        }
        if (contractTypeRepository.existsByCodeAndIdNot(normalizedCode, id)) {
            throw new DomainException(OrganizationErrors.duplicateContractTypeCode());
        }

        type.update(normalizedCode, request.label(), Boolean.TRUE.equals(request.active()));
        return toResponse(contractTypeRepository.save(type));
    }

    @Transactional
    public void delete(UUID id) {
        ContractType type = contractTypeRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.contractTypeNotFound()));

        if (type.isSystem()) {
            throw new DomainException(OrganizationErrors.systemContractTypeProtected());
        }

        boolean referenced = referenceCheckers.stream().anyMatch(checker -> checker.isContractTypeReferenced(id));
        if (referenced) {
            throw new DomainException(OrganizationErrors.contractTypeReferenced());
        }
        contractTypeRepository.deleteById(id);
    }

    private static ContractTypeResponse toResponse(ContractType ct) {
        return new ContractTypeResponse(
                ct.getId(),
                ct.getCode(),
                ct.getLabel(),
                ct.isSystem(),
                ct.isActive(),
                ct.getCreatedAtUtc(),
                ct.getUpdatedAtUtc(),
                ct.getRowVersion());
    }
}
