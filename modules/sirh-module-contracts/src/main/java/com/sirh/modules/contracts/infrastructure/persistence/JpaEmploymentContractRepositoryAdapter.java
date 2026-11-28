package com.sirh.modules.contracts.infrastructure.persistence;

import com.sirh.modules.contracts.application.ports.EmploymentContractRepository;
import com.sirh.modules.contracts.domain.EmploymentContract;
import com.sirh.modules.contracts.infrastructure.persistence.entity.EmploymentContractJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaEmploymentContractRepositoryAdapter implements EmploymentContractRepository {

    private final SpringDataEmploymentContractRepository springRepo;

    public JpaEmploymentContractRepositoryAdapter(SpringDataEmploymentContractRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<EmploymentContract> findById(UUID id) {
        return springRepo.findById(id).map(JpaEmploymentContractRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<EmploymentContract> findByPositionId(UUID positionId) {
        return springRepo.findByPositionId(positionId).map(JpaEmploymentContractRepositoryAdapter::toDomain);
    }

    @Override
    public List<EmploymentContract> findAll() {
        return springRepo.findAll().stream()
                .map(JpaEmploymentContractRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsByPositionId(UUID positionId) {
        return springRepo.existsByPositionId(positionId);
    }

    @Override
    public EmploymentContract save(EmploymentContract contract) {
        EmploymentContractJpaEntity entity =
                springRepo.findById(contract.getId()).orElseGet(EmploymentContractJpaEntity::new);
        entity.setId(contract.getId());
        entity.setPositionId(contract.getPositionId());
        entity.setEmployeeId(contract.getEmployeeId());
        entity.setContractTypeId(contract.getContractTypeId());
        entity.setContractModelId(contract.getContractModelId());
        entity.setTitle(contract.getTitle());
        entity.setStatus(contract.getStatus());
        entity.setSignedAt(contract.getSignedAt());
        entity.setStorageKey(contract.getStorageKey());
        entity.setOriginalFileName(contract.getOriginalFileName());
        entity.setContentType(contract.getContentType());
        entity.setSizeBytes(contract.getSizeBytes());
        entity.setSha256Hash(contract.getSha256Hash());
        entity.setGenerated(contract.isGenerated());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static EmploymentContract toDomain(EmploymentContractJpaEntity e) {
        return EmploymentContract.reconstitute(
                e.getId(),
                e.getPositionId(),
                e.getEmployeeId(),
                e.getContractTypeId(),
                e.getContractModelId(),
                e.getTitle(),
                e.getStatus(),
                e.getSignedAt(),
                e.getStorageKey(),
                e.getOriginalFileName(),
                e.getContentType(),
                e.getSizeBytes(),
                e.getSha256Hash(),
                e.isGenerated(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
