package com.sirh.modules.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.EmailMessage;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.modules.identity.application.dto.AuthDtos.ForgotPasswordRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.ResetPasswordRequest;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.PasswordResetTokenRepository;
import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.application.ports.TokenHasher;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.PasswordResetToken;
import com.sirh.modules.identity.domain.RoleCode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PasswordServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-11-28T12:00:00Z");

    private IdentityUserRepository userRepository;
    private RefreshTokenRepository refreshTokenRepository;
    private PasswordResetTokenRepository resetTokenRepository;
    private PasswordHasher passwordHasher;
    private TokenHasher tokenHasher;
    private EmailService emailService;
    private PasswordService passwordService;

    @BeforeEach
    void setUp() {
        userRepository = mock(IdentityUserRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        resetTokenRepository = mock(PasswordResetTokenRepository.class);
        passwordHasher = mock(PasswordHasher.class);
        tokenHasher = mock(TokenHasher.class);
        emailService = mock(EmailService.class);

        passwordService = new PasswordService(
                userRepository,
                refreshTokenRepository,
                resetTokenRepository,
                passwordHasher,
                tokenHasher,
                emailService,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldRespect60SecondCooldownOnForgotPassword() {
        IdentityUser user =
                IdentityUser.create(UUID.randomUUID(), "emp@nova-conseil.fr", "hash", Set.of(RoleCode.EMPLOYEE));
        PasswordResetToken recent = PasswordResetToken.issue(user.getId(), "otp-hash", FIXED_NOW.minusSeconds(20));

        when(userRepository.findByEmail("emp@nova-conseil.fr")).thenReturn(Optional.of(user));
        when(resetTokenRepository.findLatestByUserId(user.getId())).thenReturn(Optional.of(recent));

        passwordService.requestPasswordReset(new ForgotPasswordRequest("emp@nova-conseil.fr"));

        verify(emailService, never()).send(any(EmailMessage.class));
    }

    @Test
    void shouldInvalidateOtpAfterFiveFailedResetAttempts() {
        IdentityUser user =
                IdentityUser.create(UUID.randomUUID(), "emp@nova-conseil.fr", "hash", Set.of(RoleCode.EMPLOYEE));
        PasswordResetToken token = PasswordResetToken.issue(user.getId(), "real-hash", FIXED_NOW.minusSeconds(120));

        when(userRepository.findByEmail("emp@nova-conseil.fr")).thenReturn(Optional.of(user));
        when(resetTokenRepository.findLatestByUserId(user.getId())).thenReturn(Optional.of(token));
        when(tokenHasher.sha256Hex("000000")).thenReturn("wrong-hash");
        when(tokenHasher.constantTimeEquals("wrong-hash", "real-hash")).thenReturn(false);

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> passwordService.resetPassword(
                            new ResetPasswordRequest("emp@nova-conseil.fr", "000000", "NewSecurePass1!")))
                    .isInstanceOf(DomainException.class);
        }

        assertThat(token.getFailedAttempts()).isEqualTo(5);
        assertThat(token.isUsable(FIXED_NOW)).isFalse();
    }

    @Test
    void shouldResetPasswordAndRevokeAllRefreshTokensOnValidOtp() {
        IdentityUser user =
                IdentityUser.create(UUID.randomUUID(), "emp@nova-conseil.fr", "old-hash", Set.of(RoleCode.EMPLOYEE));
        PasswordResetToken token = PasswordResetToken.issue(user.getId(), "valid-hash", FIXED_NOW.minusSeconds(120));

        when(userRepository.findByEmail("emp@nova-conseil.fr")).thenReturn(Optional.of(user));
        when(resetTokenRepository.findLatestByUserId(user.getId())).thenReturn(Optional.of(token));
        when(tokenHasher.sha256Hex("654321")).thenReturn("valid-hash");
        when(tokenHasher.constantTimeEquals("valid-hash", "valid-hash")).thenReturn(true);
        when(passwordHasher.hash("NewSecurePass1!")).thenReturn("new-hash");

        passwordService.resetPassword(new ResetPasswordRequest("emp@nova-conseil.fr", "654321", "NewSecurePass1!"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(token.getUsedAtUtc()).isEqualTo(FIXED_NOW);
        verify(refreshTokenRepository).revokeAllByUserId(user.getId(), FIXED_NOW);
    }
}
