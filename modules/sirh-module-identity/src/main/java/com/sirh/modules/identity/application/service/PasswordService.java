package com.sirh.modules.identity.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.EmailMessage;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.modules.identity.application.dto.AuthDtos.ChangePasswordRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.ForgotPasswordRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.ResetPasswordRequest;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.PasswordResetTokenRepository;
import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.application.ports.TokenHasher;
import com.sirh.modules.identity.domain.IdentityErrors;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.PasswordPolicy;
import com.sirh.modules.identity.domain.PasswordResetToken;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public class PasswordService {

    private final IdentityUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordHasher passwordHasher;
    private final TokenHasher tokenHasher;
    private final EmailService emailService;
    private final Clock clock;

    public PasswordService(
            IdentityUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordHasher passwordHasher,
            TokenHasher tokenHasher,
            EmailService emailService,
            Clock clock) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordHasher = passwordHasher;
        this.tokenHasher = tokenHasher;
        this.emailService = emailService;
        this.clock = clock;
    }

    @Transactional
    public void changePassword(CurrentUser currentUser, ChangePasswordRequest request) {
        PasswordPolicy.validate(request.newPassword()).ifPresent(err -> {
            throw new DomainException(err);
        });

        IdentityUser user = userRepository
                .findById(currentUser.userId())
                .orElseThrow(() -> new DomainException(IdentityErrors.userNotFound()));

        if (!passwordHasher.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new DomainException(IdentityErrors.invalidCurrentPassword());
        }

        user.changePasswordHash(passwordHasher.hash(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId(), clock.instant());
    }

    @Transactional
    public void requestPasswordReset(ForgotPasswordRequest request) {
        Instant now = clock.instant();
        String normalizedEmail = IdentityUser.normalizeEmail(request.email());

        Optional<IdentityUser> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            // Always return 202 Accepted silently to prevent account enumeration
            return;
        }

        IdentityUser user = userOpt.get();
        Optional<PasswordResetToken> latestToken = passwordResetTokenRepository.findLatestByUserId(user.getId());
        if (latestToken.isPresent() && latestToken.get().isInCooldown(now)) {
            // Enforce 60s cooldown silently while preserving generic 202 Accepted response
            return;
        }

        passwordResetTokenRepository.invalidateActiveTokensByUserId(user.getId(), now);

        String otpCode = tokenHasher.generateSixDigitOtp();
        String otpHash = tokenHasher.sha256Hex(otpCode);
        PasswordResetToken resetToken = PasswordResetToken.issue(user.getId(), otpHash, now);
        passwordResetTokenRepository.save(resetToken);

        String subject = "SIRH — Code de réinitialisation de mot de passe";
        String textBody = "Votre code de vérification à 6 chiffres est : "
                + otpCode
                + "\nCe code expire dans 15 minutes. Si vous n'êtes pas à l'origine de cette demande, ignorez cet e-mail.";
        String htmlBody = "<p>Bonjour,</p>"
                + "<p>Votre code de réinitialisation de mot de passe SIRH est : <strong>"
                + otpCode
                + "</strong></p>"
                + "<p>Ce code expire dans 15 minutes (maximum 5 tentatives).</p>";

        emailService.send(new EmailMessage(user.getEmail(), subject, htmlBody, textBody));
    }

    @Transactional(noRollbackFor = DomainException.class)
    public void resetPassword(ResetPasswordRequest request) {
        PasswordPolicy.validate(request.newPassword()).ifPresent(err -> {
            throw new DomainException(err);
        });

        Instant now = clock.instant();
        String normalizedEmail = IdentityUser.normalizeEmail(request.email());

        IdentityUser user = userRepository
                .findByEmail(normalizedEmail)
                .filter(IdentityUser::isActive)
                .orElseThrow(() -> new DomainException(IdentityErrors.invalidResetOtp()));

        PasswordResetToken token = passwordResetTokenRepository
                .findLatestByUserId(user.getId())
                .filter(t -> t.isUsable(now))
                .orElseThrow(() -> new DomainException(IdentityErrors.invalidResetOtp()));

        String presentedHash = tokenHasher.sha256Hex(request.otpCode().trim());
        if (!tokenHasher.constantTimeEquals(presentedHash, token.getCodeHash())) {
            token.recordFailedAttempt(now);
            passwordResetTokenRepository.save(token);
            throw new DomainException(IdentityErrors.invalidResetOtp());
        }

        token.markUsed(now);
        passwordResetTokenRepository.save(token);

        user.changePasswordHash(passwordHasher.hash(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId(), now);
    }
}
