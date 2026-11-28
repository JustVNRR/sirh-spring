package com.sirh.modules.identity.application.ports;

import com.sirh.buildingblocks.application.CurrentUser;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface JwtTokenProvider {

    GeneratedAccessToken generateAccessToken(
            UUID userId, UUID employeeId, String email, Set<String> roles, Set<String> permissions, Instant now);

    Optional<CurrentUser> parseAndValidate(String token);

    record GeneratedAccessToken(String token, Instant expiresAtUtc, long expiresInSeconds) {}
}
