package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.domain.Employee;
import com.sirh.modules.humanresources.infrastructure.persistence.entity.EmployeeJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaEmployeeRepositoryAdapter implements EmployeeRepository {

    private final SpringDataEmployeeRepository springRepo;

    public JpaEmployeeRepositoryAdapter(SpringDataEmployeeRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<Employee> findById(UUID id) {
        return springRepo.findById(id).map(JpaEmployeeRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<Employee> findByUserId(UUID userId) {
        return springRepo.findByUserId(userId).map(JpaEmployeeRepositoryAdapter::toDomain);
    }

    @Override
    public List<Employee> findAll() {
        return springRepo.findAll().stream()
                .map(JpaEmployeeRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(UUID id) {
        return springRepo.existsById(id);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return springRepo.existsBySlug(slug);
    }

    @Override
    public boolean existsByProfessionalEmailIgnoreCase(String professionalEmail) {
        return springRepo.existsByProfessionalEmailIgnoreCase(professionalEmail);
    }

    @Override
    public Employee save(Employee employee) {
        EmployeeJpaEntity entity = springRepo.findById(employee.getId()).orElseGet(EmployeeJpaEntity::new);
        entity.setId(employee.getId());
        entity.setUserId(employee.getUserId());
        entity.setCompanyId(employee.getCompanyId());
        entity.setFirstName(employee.getFirstName());
        entity.setLastName(employee.getLastName());
        entity.setSlug(employee.getSlug());
        entity.setProfessionalEmail(employee.getProfessionalEmail());
        entity.setPersonalEmail(employee.getPersonalEmail());
        entity.setPersonalPhone(employee.getPersonalPhone());
        entity.setAddress(employee.getAddress());
        entity.setBirthDate(employee.getBirthDate());
        entity.setNationalId(employee.getNationalId());
        entity.setActive(employee.isActive());
        return toDomain(springRepo.saveAndFlush(entity));
    }

    private static Employee toDomain(EmployeeJpaEntity e) {
        return Employee.reconstitute(
                e.getId(),
                e.getUserId(),
                e.getCompanyId(),
                e.getFirstName(),
                e.getLastName(),
                e.getSlug(),
                e.getProfessionalEmail(),
                e.getPersonalEmail(),
                e.getPersonalPhone(),
                e.getAddress(),
                e.getBirthDate(),
                e.getNationalId(),
                e.isActive(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
