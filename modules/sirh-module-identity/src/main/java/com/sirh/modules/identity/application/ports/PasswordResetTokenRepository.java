package com.sirh.modules.identity.application.ports;

import com.sirh.modules.identity.domain.PasswordResetToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository {

    Optional<PasswordResetToken> findLatestByUserId(UUID userId);

    PasswordResetToken save(PasswordResetToken token);

    void invalidateActiveTokensByUserId(UUID userId, Instant now);
}
