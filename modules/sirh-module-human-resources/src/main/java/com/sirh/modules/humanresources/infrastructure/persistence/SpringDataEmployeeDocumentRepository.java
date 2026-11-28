package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.infrastructure.persistence.entity.EmployeeDocumentJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEmployeeDocumentRepository extends JpaRepository<EmployeeDocumentJpaEntity, UUID> {

    List<EmployeeDocumentJpaEntity> findByEmployeeId(UUID employeeId);
}
