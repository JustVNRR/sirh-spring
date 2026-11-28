package com.sirh.modules.contracts.infrastructure.persistence;

import com.sirh.modules.contracts.infrastructure.persistence.entity.ContractModelJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataContractModelRepository extends JpaRepository<ContractModelJpaEntity, UUID> {

    boolean existsBySlug(String slug);
}
