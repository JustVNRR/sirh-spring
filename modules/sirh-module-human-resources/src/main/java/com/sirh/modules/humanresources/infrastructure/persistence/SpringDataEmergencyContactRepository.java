package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.infrastructure.persistence.entity.EmergencyContactJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEmergencyContactRepository extends JpaRepository<EmergencyContactJpaEntity, UUID> {

    List<EmergencyContactJpaEntity> findByEmployeeIdOrderByCreatedAtUtcAsc(UUID employeeId);

    long countByEmployeeId(UUID employeeId);
}
