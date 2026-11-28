package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.infrastructure.persistence.entity.UserJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataUserRepository extends JpaRepository<UserJpaEntity, UUID> {

    Optional<UserJpaEntity> findByEmail(String email);

    Optional<UserJpaEntity> findByEmployeeId(UUID employeeId);

    boolean existsByEmail(String email);

    List<UserJpaEntity> findByActiveTrue();
}
