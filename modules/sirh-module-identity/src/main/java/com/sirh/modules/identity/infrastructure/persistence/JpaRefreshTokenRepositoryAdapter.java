package com.sirh.modules.identity.infrastructure.persistence;

import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.domain.RefreshToken;
import com.sirh.modules.identity.infrastructure.persistence.entity.RefreshTokenJpaEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public class JpaRefreshTokenRepositoryAdapter implements RefreshTokenRepository {

    private final SpringDataRefreshTokenRepository jpaRepository;

    public JpaRefreshTokenRepositoryAdapter(SpringDataRefreshTokenRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        RefreshTokenJpaEntity entity = jpaRepository.findById(token.getId()).orElseGet(RefreshTokenJpaEntity::new);
        entity.setId(token.getId());
        entity.setUserId(token.getUserId());
        entity.setFamilyId(token.getFamilyId());
        entity.setTokenHash(token.getTokenHash());
        entity.setExpiresAtUtc(token.getExpiresAtUtc());
        entity.setCreatedAtUtc(token.getCreatedAtUtc());
        entity.setRevokedAtUtc(token.getRevokedAtUtc());
        entity.setReplacedByTokenHash(token.getReplacedByTokenHash());
        entity.setCreatedByIp(token.getCreatedByIp());
        entity.setUserAgent(token.getUserAgent());
        return toDomain(jpaRepository.saveAndFlush(entity));
    }

    @Override
    public void revokeAllByUserId(UUID userId, Instant revokedAtUtc) {
        jpaRepository.revokeAllByUserId(userId, revokedAtUtc);
    }

    @Override
    public void revokeAllByFamilyId(UUID familyId, Instant revokedAtUtc) {
        jpaRepository.revokeAllByFamilyId(familyId, revokedAtUtc);
    }

    private RefreshToken toDomain(RefreshTokenJpaEntity e) {
        return new RefreshToken(
                e.getId(),
                e.getUserId(),
                e.getFamilyId(),
                e.getTokenHash(),
                e.getExpiresAtUtc(),
                e.getCreatedAtUtc(),
                e.getRevokedAtUtc(),
                e.getReplacedByTokenHash(),
                e.getCreatedByIp(),
                e.getUserAgent());
    }
}
