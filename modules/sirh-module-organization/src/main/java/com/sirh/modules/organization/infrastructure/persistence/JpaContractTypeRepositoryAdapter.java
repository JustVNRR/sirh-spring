package com.sirh.modules.organization.infrastructure.persistence;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.application.ports.ContractTypeRepository;
import com.sirh.modules.organization.domain.ContractType;
import com.sirh.modules.organization.infrastructure.persistence.entity.ContractTypeJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

public class JpaContractTypeRepositoryAdapter implements ContractTypeRepository {

    private final SpringDataContractTypeRepository jpaRepository;

    public JpaContractTypeRepositoryAdapter(SpringDataContractTypeRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public PagedResult<ContractType> findPaged(String search, Boolean active, PagedRequest pagedRequest) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<ContractTypeJpaEntity> page = jpaRepository.search(
                normalizedSearch, active, PageRequest.of(pagedRequest.zeroBasedPage(), pagedRequest.pageSize()));
        return PagedResult.of(
                page.getContent().stream().map(this::toDomain).toList(),
                pagedRequest.page(),
                pagedRequest.pageSize(),
                page.getTotalElements());
    }

    @Override
    public Optional<ContractType> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<ContractType> findByCode(String code) {
        return jpaRepository.findByCode(code).map(this::toDomain);
    }

    @Override
    public boolean existsByCode(String code) {
        return jpaRepository.existsByCode(code);
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, UUID excludedId) {
        return jpaRepository.existsByCodeAndIdNot(code, excludedId);
    }

    @Override
    public ContractType save(ContractType contractType) {
        ContractTypeJpaEntity entity =
                jpaRepository.findById(contractType.getId()).orElseGet(ContractTypeJpaEntity::new);
        entity.setId(contractType.getId());
        entity.setCode(contractType.getCode());
        entity.setLabel(contractType.getLabel());
        entity.setSystem(contractType.isSystem());
        entity.setActive(contractType.isActive());
        return toDomain(jpaRepository.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    private ContractType toDomain(ContractTypeJpaEntity e) {
        return new ContractType(
                e.getId(),
                e.getCode(),
                e.getLabel(),
                e.isSystem(),
                e.isActive(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
