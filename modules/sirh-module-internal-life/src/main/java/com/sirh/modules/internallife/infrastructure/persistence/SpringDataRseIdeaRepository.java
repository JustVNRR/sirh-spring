package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.infrastructure.persistence.entity.RseIdeaJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataRseIdeaRepository extends JpaRepository<RseIdeaJpaEntity, UUID> {

    List<RseIdeaJpaEntity> findByAuthorEmployeeId(UUID authorEmployeeId);

    boolean existsByLocationId(UUID locationId);
}
