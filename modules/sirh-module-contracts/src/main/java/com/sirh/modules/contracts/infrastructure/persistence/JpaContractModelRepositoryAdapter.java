package com.sirh.modules.contracts.infrastructure.persistence;

import com.sirh.modules.contracts.application.ports.ContractModelRepository;
import com.sirh.modules.contracts.domain.ContractModel;
import com.sirh.modules.contracts.infrastructure.persistence.entity.ContractModelJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaContractModelRepositoryAdapter implements ContractModelRepository {

    private final SpringDataContractModelRepository springRepo;

    public JpaContractModelRepositoryAdapter(SpringDataContractModelRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<ContractModel> findById(UUID id) {
        return springRepo.findById(id).map(JpaContractModelRepositoryAdapter::toDomain);
    }

    @Override
    public List<ContractModel> findAll() {
        return springRepo.findAll().stream()
                .map(JpaContractModelRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsBySlug(String slug) {
        return springRepo.existsBySlug(slug);
    }

    @Override
    public ContractModel save(ContractModel model) {
        ContractModelJpaEntity entity =
                springRepo.findById(model.getId()).orElseGet(ContractModelJpaEntity::new);
        entity.setId(model.getId());
        entity.setCompanyId(model.getCompanyId());
        entity.setContractTypeId(model.getContractTypeId());
        entity.setName(model.getName());
        entity.setSlug(model.getSlug());
        entity.setDescription(model.getDescription());
        entity.setTemplateContent(model.getTemplateContent());
        entity.setActive(model.isActive());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static ContractModel toDomain(ContractModelJpaEntity e) {
        return ContractModel.reconstitute(
                e.getId(),
                e.getCompanyId(),
                e.getContractTypeId(),
                e.getName(),
                e.getSlug(),
                e.getDescription(),
                e.getTemplateContent(),
                e.isActive(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
