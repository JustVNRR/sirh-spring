package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.infrastructure.persistence.entity.PermissionJpaEntity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SpringDataPermissionRepository extends JpaRepository<PermissionJpaEntity, UUID> {

    List<PermissionJpaEntity> findAllByOrderByModuleAscCodeAsc();

    @Query("select p.code from PermissionJpaEntity p where p.code in :codes")
    Set<String> findExistingCodes(Set<String> codes);

    boolean existsByCode(String code);
}
