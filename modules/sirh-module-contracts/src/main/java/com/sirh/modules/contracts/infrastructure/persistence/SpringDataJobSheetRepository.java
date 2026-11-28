package com.sirh.modules.contracts.infrastructure.persistence;

import com.sirh.modules.contracts.infrastructure.persistence.entity.JobSheetJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataJobSheetRepository extends JpaRepository<JobSheetJpaEntity, UUID> {

    Optional<JobSheetJpaEntity> findByPositionId(UUID positionId);

    boolean existsByPositionId(UUID positionId);
}
