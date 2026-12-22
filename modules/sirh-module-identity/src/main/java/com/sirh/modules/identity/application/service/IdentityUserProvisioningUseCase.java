package com.sirh.modules.identity.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.domain.DomainError;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.domain.IdentityErrors;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.PasswordPolicy;
import com.sirh.modules.identity.domain.RoleCode;
import java.time.Clock;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inter-module port implementation allowing HumanResources to provision, update, and toggle Identity accounts
 * without any direct module-to-module imports (ADR-01 / ADR-03).
 */
public class IdentityUserProvisioningUseCase implements IdentityUserProvisioningService {

    private final IdentityUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordHasher passwordHasher;
    private final Clock clock;

    public IdentityUserProvisioningUseCase(
            IdentityUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordHasher passwordHasher,
            Clock clock) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ProvisionedUser createUserAccount(
            UUID employeeId, String email, String rawPassword, Set<String> roleCodes, Set<String> actorRoles) {
        String normalizedEmail = IdentityUser.normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DomainException(IdentityErrors.emailAlreadyExists());
        }
        PasswordPolicy.validate(rawPassword).ifPresent(err -> {
            throw new DomainException(err);
        });

        Set<RoleCode> parsedRoles = parseRoleCodes(roleCodes);
        enforceAntiEscalation(Set.of(), parsedRoles, actorRoles);

        IdentityUser user =
                IdentityUser.create(employeeId, normalizedEmail, passwordHasher.hash(rawPassword), parsedRoles);
        IdentityUser saved = userRepository.save(user);
        return new ProvisionedUser(
                saved.getId(),
                saved.getEmail(),
                saved.getRoles().stream().map(RoleCode::name).collect(Collectors.toSet()));
    }

    @Override
    @Transactional
    public void updateUserRoles(UUID userId, Set<String> roleCodes, Set<String> actorRoles) {
        IdentityUser user =
                userRepository.findById(userId).orElseThrow(() -> new DomainException(IdentityErrors.userNotFound()));
        Set<RoleCode> nextRoles = parseRoleCodes(roleCodes);
        enforceAntiEscalation(user.getRoles(), nextRoles, actorRoles);
        user.replaceRoles(nextRoles);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void deactivateUserAndRevokeSessions(UUID userId, Set<String> actorRoles) {
        IdentityUser user =
                userRepository.findById(userId).orElseThrow(() -> new DomainException(IdentityErrors.userNotFound()));
        enforceCanTogglePrivileged(user, actorRoles);
        user.deactivate();
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(userId, clock.instant());
    }

    @Override
    @Transactional
    public void activateUser(UUID userId, Set<String> actorRoles) {
        IdentityUser user =
                userRepository.findById(userId).orElseThrow(() -> new DomainException(IdentityErrors.userNotFound()));
        enforceCanTogglePrivileged(user, actorRoles);
        user.activate();
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(IdentityUser.normalizeEmail(email));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Optional<UUID> findUserIdByEmployeeId(UUID employeeId) {
        return userRepository.findByEmployeeId(employeeId).map(IdentityUser::getId);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> getRoleCodesByUserId(UUID userId) {
        return userRepository
                .findById(userId)
                .map(u -> u.getRoles().stream().map(RoleCode::name).collect(Collectors.toSet()))
                .orElse(Set.of());
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<UserRecipient> findActiveRecipientsByRoleCodes(Set<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return java.util.List.of();
        }
        Set<String> normalized = roleCodes.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (normalized.isEmpty()) {
            return java.util.List.of();
        }
        return userRepository.findAllActive().stream()
                .filter(u -> u.getRoles().stream().map(RoleCode::name).anyMatch(normalized::contains))
                .map(u -> new UserRecipient(u.getId(), u.getEmployeeId(), u.getEmail()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> resolveRoleCodes(Collection<String> rawRoleCodes) {
        if (rawRoleCodes == null || rawRoleCodes.isEmpty()) {
            return List.of();
        }
        Set<String> resolved = new HashSet<>();
        for (String code : rawRoleCodes) {
            if (code == null || code.isBlank()) {
                throw new DomainException(DomainError.validation(
                        "identity.invalid_role", "Target role codes cannot contain empty values."));
            }
            String trimmed = code.trim();
            RoleCode role = RoleCode.fromCode(trimmed)
                    .orElseThrow(() -> new DomainException(
                            DomainError.validation("identity.invalid_role", "Unknown role code: " + trimmed)));
            resolved.add(role.name());
        }
        return resolved.stream().sorted().toList();
    }

    private static Set<RoleCode> parseRoleCodes(Set<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return Set.of(RoleCode.EMPLOYEE);
        }
        Set<RoleCode> parsed = new HashSet<>();
        for (String code : roleCodes) {
            RoleCode role = RoleCode.fromCode(code)
                    .orElseThrow(() -> new DomainException(
                            DomainError.validation("identity.invalid_role", "Unknown role code: " + code)));
            parsed.add(role);
        }
        return parsed;
    }

    private static void enforceAntiEscalation(
            Set<RoleCode> currentRoles, Set<RoleCode> targetRoles, Set<String> actorRoles) {
        boolean actorIsSuperAdmin = actorRoles != null && actorRoles.contains(RoleCode.SUPER_ADMIN.name());
        boolean actorIsAdmin = actorIsSuperAdmin || (actorRoles != null && actorRoles.contains(RoleCode.ADMIN.name()));

        boolean touchesSuperAdmin =
                currentRoles.contains(RoleCode.SUPER_ADMIN) != targetRoles.contains(RoleCode.SUPER_ADMIN)
                        || targetRoles.contains(RoleCode.SUPER_ADMIN);
        if (touchesSuperAdmin && !actorIsSuperAdmin) {
            throw new DomainException(IdentityErrors.superAdminEscalationForbidden());
        }

        boolean touchesAdmin = currentRoles.contains(RoleCode.ADMIN) != targetRoles.contains(RoleCode.ADMIN)
                || (currentRoles.isEmpty() && targetRoles.contains(RoleCode.ADMIN));
        if (touchesAdmin && !actorIsAdmin) {
            throw new DomainException(IdentityErrors.privilegedAccountEscalationForbidden());
        }
    }

    private static void enforceCanTogglePrivileged(IdentityUser targetUser, Set<String> actorRoles) {
        boolean actorIsSuperAdmin = actorRoles != null && actorRoles.contains(RoleCode.SUPER_ADMIN.name());
        boolean actorIsAdmin = actorIsSuperAdmin || (actorRoles != null && actorRoles.contains(RoleCode.ADMIN.name()));

        if (targetUser.getRoles().contains(RoleCode.SUPER_ADMIN) && !actorIsSuperAdmin) {
            throw new DomainException(IdentityErrors.superAdminEscalationForbidden());
        }
        if (targetUser.getRoles().contains(RoleCode.ADMIN) && !actorIsAdmin) {
            throw new DomainException(IdentityErrors.privilegedAccountEscalationForbidden());
        }
    }
}
