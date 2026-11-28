package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.infrastructure.persistence.entity.RoleJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataRoleRepository extends JpaRepository<RoleJpaEntity, UUID> {

    List<RoleJpaEntity> findAllByOrderByPriorityAsc();

    Optional<RoleJpaEntity> findByCode(String code);

    List<RoleJpaEntity> findByCodeIn(Set<String> codes);
}
