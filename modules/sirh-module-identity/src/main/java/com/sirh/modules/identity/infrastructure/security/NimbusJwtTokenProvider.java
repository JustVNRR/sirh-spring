package com.sirh.modules.identity.infrastructure.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.modules.identity.application.ports.JwtTokenProvider;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class NimbusJwtTokenProvider implements JwtTokenProvider {

    private final JWSSigner signer;
    private final JWSVerifier verifier;
    private final String issuer;
    private final Duration accessTokenTtl;

    public NimbusJwtTokenProvider(JwtProperties properties) {
        byte[] secretBytes = properties.signingKey().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException("JWT signing key must be at least 32 bytes for HS256.");
        }
        try {
            this.signer = new MACSigner(secretBytes);
            this.verifier = new MACVerifier(secretBytes);
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to initialize HMAC-SHA256 JWT signer/verifier", e);
        }
        this.issuer = properties.issuer();
        this.accessTokenTtl = Duration.ofMinutes(properties.accessTokenMinutes());
    }

    @Override
    public GeneratedAccessToken generateAccessToken(
            UUID userId, UUID employeeId, String email, Set<String> roles, Set<String> permissions, Instant now) {
        Instant expiresAt = now.plus(accessTokenTtl);

        JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(userId.toString())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(expiresAt))
                .jwtID(UUID.randomUUID().toString())
                .claim("email", email)
                .claim("roles", List.copyOf(roles))
                .claim("permissions", List.copyOf(permissions));

        if (employeeId != null) {
            claimsBuilder.claim("employeeId", employeeId.toString());
        }

        SignedJWT signedJwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claimsBuilder.build());
        try {
            signedJwt.sign(signer);
            return new GeneratedAccessToken(signedJwt.serialize(), expiresAt, accessTokenTtl.toSeconds());
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign JWT access token", e);
        }
    }

    @Override
    public Optional<CurrentUser> parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())) {
                return Optional.empty();
            }
            if (!jwt.verify(verifier)) {
                return Optional.empty();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            if (!issuer.equals(claims.getIssuer())) {
                return Optional.empty();
            }
            Date exp = claims.getExpirationTime();
            if (exp == null || !exp.toInstant().isAfter(Instant.now())) {
                return Optional.empty();
            }

            UUID userId = UUID.fromString(claims.getSubject());
            String empClaim = claims.getStringClaim("employeeId");
            UUID employeeId = (empClaim == null || empClaim.isBlank()) ? null : UUID.fromString(empClaim);
            String email = claims.getStringClaim("email");
            List<String> roles = claims.getStringListClaim("roles");
            List<String> permissions = claims.getStringListClaim("permissions");

            return Optional.of(new CurrentUser(
                    userId,
                    employeeId,
                    email,
                    roles == null ? Set.of() : Set.copyOf(roles),
                    permissions == null ? Set.of() : Set.copyOf(permissions)));
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
