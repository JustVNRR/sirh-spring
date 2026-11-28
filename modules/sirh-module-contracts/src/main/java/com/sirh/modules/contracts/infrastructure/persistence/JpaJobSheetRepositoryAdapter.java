package com.sirh.modules.contracts.infrastructure.persistence;

import com.sirh.modules.contracts.application.ports.JobSheetRepository;
import com.sirh.modules.contracts.domain.JobSheet;
import com.sirh.modules.contracts.infrastructure.persistence.entity.JobSheetJpaEntity;
import java.util.Optional;
import java.util.UUID;

public class JpaJobSheetRepositoryAdapter implements JobSheetRepository {

    private final SpringDataJobSheetRepository springRepo;

    public JpaJobSheetRepositoryAdapter(SpringDataJobSheetRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<JobSheet> findById(UUID id) {
        return springRepo.findById(id).map(JpaJobSheetRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<JobSheet> findByPositionId(UUID positionId) {
        return springRepo.findByPositionId(positionId).map(JpaJobSheetRepositoryAdapter::toDomain);
    }

    @Override
    public boolean existsByPositionId(UUID positionId) {
        return springRepo.existsByPositionId(positionId);
    }

    @Override
    public JobSheet save(JobSheet jobSheet) {
        JobSheetJpaEntity entity =
                springRepo.findById(jobSheet.getId()).orElseGet(JobSheetJpaEntity::new);
        entity.setId(jobSheet.getId());
        entity.setPositionId(jobSheet.getPositionId());
        entity.setEmployeeId(jobSheet.getEmployeeId());
        entity.setTitle(jobSheet.getTitle());
        entity.setSummary(jobSheet.getSummary());
        entity.setStorageKey(jobSheet.getStorageKey());
        entity.setOriginalFileName(jobSheet.getOriginalFileName());
        entity.setContentType(jobSheet.getContentType());
        entity.setSizeBytes(jobSheet.getSizeBytes());
        entity.setSha256Hash(jobSheet.getSha256Hash());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static JobSheet toDomain(JobSheetJpaEntity e) {
        return JobSheet.reconstitute(
                e.getId(),
                e.getPositionId(),
                e.getEmployeeId(),
                e.getTitle(),
                e.getSummary(),
                e.getStorageKey(),
                e.getOriginalFileName(),
                e.getContentType(),
                e.getSizeBytes(),
                e.getSha256Hash(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
