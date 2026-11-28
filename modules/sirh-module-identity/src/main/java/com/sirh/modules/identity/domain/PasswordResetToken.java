package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.BaseEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public final class PasswordResetToken extends BaseEntity {

    public static final Duration OTP_TTL = Duration.ofMinutes(15);
    public static final Duration COOLDOWN = Duration.ofSeconds(60);
    public static final int MAX_ATTEMPTS = 5;

    private final UUID userId;
    private final String codeHash;
    private final Instant expiresAtUtc;
    private final Instant createdAtUtc;
    private int failedAttempts;
    private Instant usedAtUtc;
    private Instant invalidatedAtUtc;

    public PasswordResetToken(
            UUID id,
            UUID userId,
            String codeHash,
            Instant expiresAtUtc,
            Instant createdAtUtc,
            int failedAttempts,
            Instant usedAtUtc,
            Instant invalidatedAtUtc) {
        super(id);
        this.userId = userId;
        this.codeHash = codeHash;
        this.expiresAtUtc = expiresAtUtc;
        this.createdAtUtc = createdAtUtc;
        this.failedAttempts = failedAttempts;
        this.usedAtUtc = usedAtUtc;
        this.invalidatedAtUtc = invalidatedAtUtc;
    }

    public static PasswordResetToken issue(UUID userId, String codeHash, Instant now) {
        return new PasswordResetToken(
                UuidV7Generator.nextId(), userId, codeHash, now.plus(OTP_TTL), now, 0, null, null);
    }

    public boolean isUsable(Instant now) {
        return usedAtUtc == null
                && invalidatedAtUtc == null
                && failedAttempts < MAX_ATTEMPTS
                && expiresAtUtc.isAfter(now);
    }

    public boolean isInCooldown(Instant now) {
        return createdAtUtc.plus(COOLDOWN).isAfter(now);
    }

    public void recordFailedAttempt(Instant now) {
        this.failedAttempts++;
        if (this.failedAttempts >= MAX_ATTEMPTS) {
            this.invalidatedAtUtc = now;
        }
    }

    public void markUsed(Instant now) {
        this.usedAtUtc = now;
    }

    public void invalidate(Instant now) {
        this.invalidatedAtUtc = now;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public Instant getExpiresAtUtc() {
        return expiresAtUtc;
    }

    public Instant getCreatedAtUtc() {
        return createdAtUtc;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public Instant getUsedAtUtc() {
        return usedAtUtc;
    }

    public Instant getInvalidatedAtUtc() {
        return invalidatedAtUtc;
    }
}
