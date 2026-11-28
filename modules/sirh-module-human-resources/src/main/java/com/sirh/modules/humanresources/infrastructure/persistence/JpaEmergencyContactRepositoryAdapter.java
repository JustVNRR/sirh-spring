package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.application.ports.EmergencyContactRepository;
import com.sirh.modules.humanresources.domain.EmergencyContact;
import com.sirh.modules.humanresources.infrastructure.persistence.entity.EmergencyContactJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaEmergencyContactRepositoryAdapter implements EmergencyContactRepository {

    private final SpringDataEmergencyContactRepository springRepo;

    public JpaEmergencyContactRepositoryAdapter(SpringDataEmergencyContactRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<EmergencyContact> findById(UUID id) {
        return springRepo.findById(id).map(JpaEmergencyContactRepositoryAdapter::toDomain);
    }

    @Override
    public List<EmergencyContact> findByEmployeeId(UUID employeeId) {
        return springRepo.findByEmployeeIdOrderByCreatedAtUtcAsc(employeeId).stream()
                .map(JpaEmergencyContactRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long countByEmployeeId(UUID employeeId) {
        return springRepo.countByEmployeeId(employeeId);
    }

    @Override
    public EmergencyContact save(EmergencyContact contact) {
        EmergencyContactJpaEntity entity =
                springRepo.findById(contact.getId()).orElseGet(EmergencyContactJpaEntity::new);
        entity.setId(contact.getId());
        entity.setEmployeeId(contact.getEmployeeId());
        entity.setFirstName(contact.getFirstName());
        entity.setLastName(contact.getLastName());
        entity.setRelationship(contact.getRelationship());
        entity.setPhoneNumber(contact.getPhoneNumber());
        entity.setSecondaryPhone(contact.getSecondaryPhone());
        entity.setEmail(contact.getEmail());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static EmergencyContact toDomain(EmergencyContactJpaEntity e) {
        return EmergencyContact.reconstitute(
                e.getId(),
                e.getEmployeeId(),
                e.getFirstName(),
                e.getLastName(),
                e.getRelationship(),
                e.getPhoneNumber(),
                e.getSecondaryPhone(),
                e.getEmail(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
