package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.infrastructure.persistence.entity.CommonDocumentJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataCommonDocumentRepository extends JpaRepository<CommonDocumentJpaEntity, UUID> {

    boolean existsByContractTypeId(UUID contractTypeId);
}
