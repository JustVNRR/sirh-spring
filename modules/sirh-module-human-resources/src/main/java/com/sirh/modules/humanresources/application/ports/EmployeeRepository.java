package com.sirh.modules.humanresources.application.ports;

import com.sirh.modules.humanresources.domain.Employee;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository {

    Optional<Employee> findById(UUID id);

    Optional<Employee> findByUserId(UUID userId);

    List<Employee> findAll();

    boolean existsById(UUID id);

    boolean existsBySlug(String slug);

    boolean existsByProfessionalEmailIgnoreCase(String professionalEmail);

    Employee save(Employee employee);
}
