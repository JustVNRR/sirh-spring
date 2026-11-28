package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.Position;
import com.sirh.modules.humanresources.infrastructure.persistence.entity.PositionJpaEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaPositionRepositoryAdapter implements PositionRepository {

    private final SpringDataPositionRepository springRepo;

    public JpaPositionRepositoryAdapter(SpringDataPositionRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<Position> findById(UUID id) {
        return springRepo.findById(id).map(JpaPositionRepositoryAdapter::toDomain);
    }

    @Override
    public List<Position> findByEmployeeIdOrderByStartAtDesc(UUID employeeId) {
        return springRepo.findByEmployeeIdOrderByStartAtDesc(employeeId).stream()
                .map(JpaPositionRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<Position> findAllActiveOn(LocalDate referenceDate) {
        return springRepo.findAllActiveOn(referenceDate).stream()
                .map(JpaPositionRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<Position> findActiveByEmployeeIdOn(UUID employeeId, LocalDate referenceDate) {
        List<PositionJpaEntity> active = springRepo.findActiveByEmployeeIdOn(employeeId, referenceDate);
        return active.isEmpty() ? Optional.empty() : Optional.of(toDomain(active.get(0)));
    }

    @Override
    public boolean existsBySlug(String slug) {
        return springRepo.existsBySlug(slug);
    }

    @Override
    public boolean existsByLocationId(UUID locationId) {
        return springRepo.existsByLocationId(locationId);
    }

    @Override
    public boolean existsByContractTypeId(UUID contractTypeId) {
        return springRepo.existsByContractTypeId(contractTypeId);
    }

    @Override
    public Position save(Position position) {
        PositionJpaEntity entity = springRepo.findById(position.getId()).orElseGet(PositionJpaEntity::new);
        entity.setId(position.getId());
        entity.setEmployeeId(position.getEmployeeId());
        entity.setCompanyId(position.getCompanyId());
        entity.setLocationId(position.getLocationId());
        entity.setContractTypeId(position.getContractTypeId());
        entity.setManagerId(position.getManagerId());
        entity.setJobTitle(position.getJobTitle());
        entity.setDepartment(position.getDepartment());
        entity.setSlug(position.getSlug());
        entity.setStartAt(position.getStartAt());
        entity.setEndAt(position.getEndAt());
        entity.setAnnualGrossSalary(position.getAnnualGrossSalary());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static Position toDomain(PositionJpaEntity e) {
        return Position.reconstitute(
                e.getId(),
                e.getEmployeeId(),
                e.getCompanyId(),
                e.getLocationId(),
                e.getContractTypeId(),
                e.getManagerId(),
                e.getJobTitle(),
                e.getDepartment(),
                e.getSlug(),
                e.getStartAt(),
                e.getEndAt(),
                e.getAnnualGrossSalary(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
