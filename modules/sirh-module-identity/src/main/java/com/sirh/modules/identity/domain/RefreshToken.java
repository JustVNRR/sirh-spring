package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.BaseEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.UUID;

public final class RefreshToken extends BaseEntity {

    private final UUID userId;
    private final UUID familyId;
    private final String tokenHash;
    private final Instant expiresAtUtc;
    private final Instant createdAtUtc;
    private Instant revokedAtUtc;
    private String replacedByTokenHash;
    private final String createdByIp;
    private final String userAgent;

    public RefreshToken(
            UUID id,
            UUID userId,
            UUID familyId,
            String tokenHash,
            Instant expiresAtUtc,
            Instant createdAtUtc,
            Instant revokedAtUtc,
            String replacedByTokenHash,
            String createdByIp,
            String userAgent) {
        super(id);
        this.userId = userId;
        this.familyId = familyId;
        this.tokenHash = tokenHash;
        this.expiresAtUtc = expiresAtUtc;
        this.createdAtUtc = createdAtUtc;
        this.revokedAtUtc = revokedAtUtc;
        this.replacedByTokenHash = replacedByTokenHash;
        this.createdByIp = createdByIp;
        this.userAgent = userAgent;
    }

    public static RefreshToken issue(
            UUID userId,
            UUID familyId,
            String tokenHash,
            Instant now,
            Instant expiresAtUtc,
            String createdByIp,
            String userAgent) {
        return new RefreshToken(
                UuidV7Generator.nextId(),
                userId,
                familyId == null ? UuidV7Generator.nextId() : familyId,
                tokenHash,
                expiresAtUtc,
                now,
                null,
                null,
                createdByIp,
                userAgent);
    }

    public boolean isRevoked() {
        return revokedAtUtc != null;
    }

    public boolean isExpired(Instant now) {
        return !expiresAtUtc.isAfter(now);
    }

    public void revoke(Instant now, String replacementHash) {
        this.revokedAtUtc = now;
        this.replacedByTokenHash = replacementHash;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getFamilyId() {
        return familyId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAtUtc() {
        return expiresAtUtc;
    }

    public Instant getCreatedAtUtc() {
        return createdAtUtc;
    }

    public Instant getRevokedAtUtc() {
        return revokedAtUtc;
    }

    public String getReplacedByTokenHash() {
        return replacedByTokenHash;
    }

    public String getCreatedByIp() {
        return createdByIp;
    }

    public String getUserAgent() {
        return userAgent;
    }
}
