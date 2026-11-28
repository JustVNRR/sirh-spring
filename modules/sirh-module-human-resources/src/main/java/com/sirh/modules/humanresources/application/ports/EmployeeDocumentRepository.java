package com.sirh.modules.humanresources.application.ports;

import com.sirh.modules.humanresources.domain.EmployeeDocument;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeDocumentRepository {

    Optional<EmployeeDocument> findById(UUID id);

    List<EmployeeDocument> findAll();

    List<EmployeeDocument> findByEmployeeId(UUID employeeId);

    EmployeeDocument save(EmployeeDocument document);

    void deleteById(UUID id);
}
