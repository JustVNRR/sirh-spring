package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.application.ports.StaffRepresentativeRepository;
import com.sirh.modules.internallife.domain.StaffRepresentative;
import com.sirh.modules.internallife.infrastructure.persistence.entity.StaffRepresentativeJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaStaffRepresentativeRepositoryAdapter implements StaffRepresentativeRepository {

    private final SpringDataStaffRepresentativeRepository springRepo;

    public JpaStaffRepresentativeRepositoryAdapter(SpringDataStaffRepresentativeRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<StaffRepresentative> findById(UUID id) {
        return springRepo.findById(id).map(JpaStaffRepresentativeRepositoryAdapter::toDomain);
    }

    @Override
    public List<StaffRepresentative> findAll() {
        return springRepo.findAll().stream()
                .map(JpaStaffRepresentativeRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsByCompanyIdAndEmailIgnoreId(UUID companyId, String normalizedEmail, UUID excludeId) {
        if (excludeId == null) {
            return springRepo.existsByCompanyIdAndEmail(companyId, normalizedEmail);
        }
        return springRepo.existsByCompanyIdAndEmailAndIdNot(companyId, normalizedEmail, excludeId);
    }

    @Override
    public StaffRepresentative save(StaffRepresentative r) {
        StaffRepresentativeJpaEntity e =
                springRepo.findById(r.getId()).orElseGet(StaffRepresentativeJpaEntity::new);
        e.setId(r.getId());
        e.setCompanyId(r.getCompanyId());
        e.setEmployeeId(r.getEmployeeId());
        e.setFirstName(r.getFirstName());
        e.setLastName(r.getLastName());
        e.setEmail(r.getEmail());
        e.setPhone(r.getPhone());
        e.setRole(r.getRole());
        e.setHarassmentAdvisor(r.isHarassmentAdvisor());
        e.setMandateStartDate(r.getMandateStartDate());
        e.setMandateEndDate(r.getMandateEndDate());
        e.setNotes(r.getNotes());
        return toDomain(springRepo.saveAndFlush(e));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static StaffRepresentative toDomain(StaffRepresentativeJpaEntity e) {
        return StaffRepresentative.reconstitute(
                e.getId(),
                e.getCompanyId(),
                e.getEmployeeId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getPhone(),
                e.getRole(),
                e.isHarassmentAdvisor(),
                e.getMandateStartDate(),
                e.getMandateEndDate(),
                e.getNotes(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
