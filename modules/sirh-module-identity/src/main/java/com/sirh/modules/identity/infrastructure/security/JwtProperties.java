package com.sirh.modules.identity.infrastructure.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sirh.jwt")
public record JwtProperties(
        @NotBlank(message = "sirh.jwt.signing-key must be configured")
                @Size(min = 32, message = "sirh.jwt.signing-key must be at least 32 characters")
                String signingKey,
        @NotBlank String issuer,
        @Min(1) long accessTokenMinutes,
        @Min(1) long refreshTokenDays) {

    public JwtProperties {
        if (issuer == null || issuer.isBlank()) {
            issuer = "sirh-spring";
        }
        if (accessTokenMinutes <= 0) {
            accessTokenMinutes = 15L;
        }
        if (refreshTokenDays <= 0) {
            refreshTokenDays = 7L;
        }
    }
}
