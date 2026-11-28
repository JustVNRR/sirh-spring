package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.application.ports.PasswordResetTokenRepository;
import com.sirh.modules.identity.domain.PasswordResetToken;
import com.sirh.modules.identity.infrastructure.persistence.entity.PasswordResetTokenJpaEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public class JpaPasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepository {

    private final SpringDataPasswordResetTokenRepository jpaRepository;

    public JpaPasswordResetTokenRepositoryAdapter(SpringDataPasswordResetTokenRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<PasswordResetToken> findLatestByUserId(UUID userId) {
        return jpaRepository.findFirstByUserIdOrderByCreatedAtUtcDesc(userId).map(this::toDomain);
    }

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        PasswordResetTokenJpaEntity entity =
                jpaRepository.findById(token.getId()).orElseGet(PasswordResetTokenJpaEntity::new);
        entity.setId(token.getId());
        entity.setUserId(token.getUserId());
        entity.setCodeHash(token.getCodeHash());
        entity.setExpiresAtUtc(token.getExpiresAtUtc());
        entity.setCreatedAtUtc(token.getCreatedAtUtc());
        entity.setFailedAttempts(token.getFailedAttempts());
        entity.setUsedAtUtc(token.getUsedAtUtc());
        entity.setInvalidatedAtUtc(token.getInvalidatedAtUtc());
        return toDomain(jpaRepository.saveAndFlush(entity));
    }

    @Override
    public void invalidateActiveTokensByUserId(UUID userId, Instant now) {
        jpaRepository.invalidateActiveTokensByUserId(userId, now);
    }

    private PasswordResetToken toDomain(PasswordResetTokenJpaEntity e) {
        return new PasswordResetToken(
                e.getId(),
                e.getUserId(),
                e.getCodeHash(),
                e.getExpiresAtUtc(),
                e.getCreatedAtUtc(),
                e.getFailedAttempts(),
                e.getUsedAtUtc(),
                e.getInvalidatedAtUtc());
    }
}
