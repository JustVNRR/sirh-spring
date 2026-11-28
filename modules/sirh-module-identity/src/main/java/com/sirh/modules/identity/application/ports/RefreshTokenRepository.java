package com.sirh.modules.identity.application.ports;

import com.sirh.modules.identity.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    RefreshToken save(RefreshToken token);

    void revokeAllByUserId(UUID userId, Instant revokedAtUtc);

    void revokeAllByFamilyId(UUID familyId, Instant revokedAtUtc);
}
