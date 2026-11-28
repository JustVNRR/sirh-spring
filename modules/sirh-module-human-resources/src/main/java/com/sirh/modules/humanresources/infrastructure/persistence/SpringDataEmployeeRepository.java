package com.sirh.modules.humanresources.infrastructure.persistence;

import com.sirh.modules.humanresources.infrastructure.persistence.entity.EmployeeJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEmployeeRepository extends JpaRepository<EmployeeJpaEntity, UUID> {

    Optional<EmployeeJpaEntity> findByUserId(UUID userId);

    boolean existsBySlug(String slug);

    boolean existsByProfessionalEmailIgnoreCase(String professionalEmail);
}
