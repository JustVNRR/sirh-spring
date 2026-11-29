package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.infrastructure.persistence.entity.RefreshTokenJpaEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SpringDataRefreshTokenRepository extends JpaRepository<RefreshTokenJpaEntity, UUID> {

    Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query(
            "update RefreshTokenJpaEntity t set t.revokedAtUtc = :revokedAt where t.userId = :userId and t.revokedAtUtc is null")
    int revokeAllByUserId(UUID userId, Instant revokedAt);

    @Modifying
    @Query(
            "update RefreshTokenJpaEntity t set t.revokedAtUtc = :revokedAt where t.familyId = :familyId and t.revokedAtUtc is null")
    int revokeAllByFamilyId(UUID familyId, Instant revokedAt);
}
