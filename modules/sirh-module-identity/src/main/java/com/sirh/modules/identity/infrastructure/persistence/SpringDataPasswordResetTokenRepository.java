package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.infrastructure.persistence.entity.PasswordResetTokenJpaEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SpringDataPasswordResetTokenRepository extends JpaRepository<PasswordResetTokenJpaEntity, UUID> {

    Optional<PasswordResetTokenJpaEntity> findFirstByUserIdOrderByCreatedAtUtcDesc(UUID userId);

    @Modifying
    @Query("update PasswordResetTokenJpaEntity t set t.invalidatedAtUtc = :now "
            + "where t.userId = :userId and t.usedAtUtc is null and t.invalidatedAtUtc is null")
    int invalidateActiveTokensByUserId(UUID userId, Instant now);
}
