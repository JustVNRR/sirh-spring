package com.sirh.modules.contracts.infrastructure.persistence;

import com.sirh.modules.contracts.infrastructure.persistence.entity.EmploymentContractJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEmploymentContractRepository extends JpaRepository<EmploymentContractJpaEntity, UUID> {

    Optional<EmploymentContractJpaEntity> findByPositionId(UUID positionId);

    boolean existsByPositionId(UUID positionId);
}
