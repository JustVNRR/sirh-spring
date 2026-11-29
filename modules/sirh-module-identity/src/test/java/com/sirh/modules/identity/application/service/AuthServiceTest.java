package com.sirh.modules.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.NotificationLookup;
import com.sirh.buildingblocks.domain.ErrorType;
import com.sirh.modules.identity.application.dto.AuthDtos.AuthTokenResponse;
import com.sirh.modules.identity.application.dto.AuthDtos.LoginRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.RefreshRequest;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.JwtTokenProvider;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.application.ports.TokenHasher;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.RefreshToken;
import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-11-28T12:00:00Z");

    private IdentityUserRepository userRepository;
    private RoleRepository roleRepository;
    private RefreshTokenRepository refreshTokenRepository;
    private PasswordHasher passwordHasher;
    private TokenHasher tokenHasher;
    private JwtTokenProvider jwtTokenProvider;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(IdentityUserRepository.class);
        roleRepository = mock(RoleRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        passwordHasher = mock(PasswordHasher.class);
        tokenHasher = mock(TokenHasher.class);
        jwtTokenProvider = mock(JwtTokenProvider.class);

        authService = new AuthService(
                userRepository,
                roleRepository,
                refreshTokenRepository,
                passwordHasher,
                tokenHasher,
                jwtTokenProvider,
                mock(HumanResourcesLookup.class),
                mock(NotificationLookup.class),
                Duration.ofDays(7),
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldRejectInactiveUserWithUnauthorized() {
        IdentityUser inactive =
                IdentityUser.create(UUID.randomUUID(), "inactive@nova-conseil.fr", "hash", Set.of(RoleCode.EMPLOYEE));
        inactive.deactivate();
        when(userRepository.findByEmail("inactive@nova-conseil.fr")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> authService.login(
                        new LoginRequest("inactive@nova-conseil.fr", "SirhDemo123!"), "127.0.0.1", "JUnit"))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.UNAUTHORIZED);
    }

    @Test
    void shouldLockAccountAfterFiveConsecutiveFailedAttempts() {
        IdentityUser user =
                IdentityUser.create(UUID.randomUUID(), "user@nova-conseil.fr", "hash", Set.of(RoleCode.EMPLOYEE));
        when(userRepository.findByEmail("user@nova-conseil.fr")).thenReturn(Optional.of(user));
        when(passwordHasher.matches(any(), eq("hash"))).thenReturn(false);

        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> authService.login(
                            new LoginRequest("user@nova-conseil.fr", "WrongPass!"), "127.0.0.1", "JUnit"))
                    .isInstanceOf(DomainException.class)
                    .extracting(e -> ((DomainException) e).getError().type())
                    .isEqualTo(ErrorType.UNAUTHORIZED);
        }

        assertThatThrownBy(() ->
                        authService.login(new LoginRequest("user@nova-conseil.fr", "WrongPass!"), "127.0.0.1", "JUnit"))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.LOCKED);

        assertThat(user.isLockedOut(FIXED_NOW)).isTrue();
    }

    @Test
    void shouldRevokeEntireFamilyWhenRevokedRefreshTokenIsReused() {
        UUID familyId = UUID.randomUUID();
        RefreshToken alreadyRevoked = new RefreshToken(
                UUID.randomUUID(),
                UUID.randomUUID(),
                familyId,
                "revoked-hash",
                FIXED_NOW.plus(Duration.ofDays(5)),
                FIXED_NOW.minus(Duration.ofHours(1)),
                FIXED_NOW.minus(Duration.ofMinutes(5)),
                "next-hash",
                "127.0.0.1",
                "JUnit");

        when(tokenHasher.sha256Hex("stolen-token")).thenReturn("revoked-hash");
        when(refreshTokenRepository.findByTokenHash("revoked-hash")).thenReturn(Optional.of(alreadyRevoked));

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("stolen-token"), "127.0.0.1", "Attacker"))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().code())
                .isEqualTo("auth.refresh_token_reused");

        verify(refreshTokenRepository).revokeAllByFamilyId(familyId, FIXED_NOW);
    }

    @Test
    void shouldRotateRefreshTokenWithinSameFamily() {
        IdentityUser user =
                IdentityUser.create(UUID.randomUUID(), "emp@nova-conseil.fr", "hash", Set.of(RoleCode.EMPLOYEE));
        UUID familyId = UUID.randomUUID();
        RefreshToken activeToken = RefreshToken.issue(
                user.getId(),
                familyId,
                "old-hash",
                FIXED_NOW.minusSeconds(60),
                FIXED_NOW.plus(Duration.ofDays(6)),
                "127.0.0.1",
                "JUnit");

        when(tokenHasher.sha256Hex("raw-old")).thenReturn("old-hash");
        when(refreshTokenRepository.findByTokenHash("old-hash")).thenReturn(Optional.of(activeToken));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(tokenHasher.generateOpaqueRefreshToken()).thenReturn("raw-new");
        when(tokenHasher.sha256Hex("raw-new")).thenReturn("new-hash");
        when(roleRepository.findByCodes(Set.of(RoleCode.EMPLOYEE)))
                .thenReturn(List.of(Role.create(RoleCode.EMPLOYEE, Set.of("employees:read:self"))));
        when(jwtTokenProvider.generateAccessToken(any(), any(), any(), any(), any(), eq(FIXED_NOW)))
                .thenReturn(new JwtTokenProvider.GeneratedAccessToken("jwt-token", FIXED_NOW.plusSeconds(900), 900));

        AuthTokenResponse response = authService.refresh(new RefreshRequest("raw-old"), "127.0.0.1", "JUnit");

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.refreshToken()).isEqualTo("raw-new");
        assertThat(activeToken.isRevoked()).isTrue();
        assertThat(activeToken.getReplacedByTokenHash()).isEqualTo("new-hash");
    }
}
