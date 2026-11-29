package com.sirh.modules.identity.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.NotificationLookup;
import com.sirh.modules.identity.application.dto.AuthDtos.ActivePositionDto;
import com.sirh.modules.identity.application.dto.AuthDtos.AuthTokenResponse;
import com.sirh.modules.identity.application.dto.AuthDtos.LoginRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.LogoutRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.MeResponse;
import com.sirh.modules.identity.application.dto.AuthDtos.RefreshRequest;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.JwtTokenProvider;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.application.ports.TokenHasher;
import com.sirh.modules.identity.domain.IdentityErrors;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.RefreshToken;
import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class AuthService {

    private final IdentityUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordHasher passwordHasher;
    private final TokenHasher tokenHasher;
    private final JwtTokenProvider jwtTokenProvider;
    private final HumanResourcesLookup humanResourcesLookup;
    private final NotificationLookup notificationLookup;
    private final Duration refreshTokenTtl;
    private final Clock clock;

    public AuthService(
            IdentityUserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordHasher passwordHasher,
            TokenHasher tokenHasher,
            JwtTokenProvider jwtTokenProvider,
            HumanResourcesLookup humanResourcesLookup,
            NotificationLookup notificationLookup,
            Duration refreshTokenTtl,
            Clock clock) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordHasher = passwordHasher;
        this.tokenHasher = tokenHasher;
        this.jwtTokenProvider = jwtTokenProvider;
        this.humanResourcesLookup = humanResourcesLookup;
        this.notificationLookup = notificationLookup;
        this.refreshTokenTtl = refreshTokenTtl;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = DomainException.class)
    public AuthTokenResponse login(LoginRequest request, String clientIp, String userAgent) {
        Instant now = clock.instant();
        String normalizedEmail = IdentityUser.normalizeEmail(request.email());

        IdentityUser user = userRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() -> new DomainException(IdentityErrors.invalidCredentials()));

        if (!user.isActive()) {
            throw new DomainException(IdentityErrors.invalidCredentials());
        }

        if (user.isLockedOut(now)) {
            throw new DomainException(IdentityErrors.accountLocked());
        }

        if (!passwordHasher.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin(now);
            userRepository.save(user);
            if (user.isLockedOut(now)) {
                throw new DomainException(IdentityErrors.accountLocked());
            }
            throw new DomainException(IdentityErrors.invalidCredentials());
        }

        user.recordSuccessfulLogin();
        userRepository.save(user);

        return issueTokenPair(user, null, now, clientIp, userAgent);
    }

    @Transactional(noRollbackFor = DomainException.class)
    public AuthTokenResponse refresh(RefreshRequest request, String clientIp, String userAgent) {
        Instant now = clock.instant();
        String presentedHash = tokenHasher.sha256Hex(request.refreshToken().trim());

        RefreshToken stored = refreshTokenRepository
                .findByTokenHash(presentedHash)
                .orElseThrow(() -> new DomainException(IdentityErrors.invalidRefreshToken()));

        if (stored.isRevoked()) {
            // Token reuse theft detection (ADR-02): revoke the entire token family immediately
            refreshTokenRepository.revokeAllByFamilyId(stored.getFamilyId(), now);
            throw new DomainException(IdentityErrors.refreshTokenReuseDetected());
        }

        if (stored.isExpired(now)) {
            stored.revoke(now, null);
            refreshTokenRepository.save(stored);
            throw new DomainException(IdentityErrors.invalidRefreshToken());
        }

        IdentityUser user = userRepository
                .findById(stored.getUserId())
                .orElseThrow(() -> new DomainException(IdentityErrors.invalidRefreshToken()));

        if (!user.isActive() || user.isLockedOut(now)) {
            refreshTokenRepository.revokeAllByFamilyId(stored.getFamilyId(), now);
            throw new DomainException(IdentityErrors.invalidRefreshToken());
        }

        String nextRawRefresh = tokenHasher.generateOpaqueRefreshToken();
        String nextHash = tokenHasher.sha256Hex(nextRawRefresh);
        stored.revoke(now, nextHash);
        refreshTokenRepository.save(stored);

        Instant refreshExpiresAt = now.plus(refreshTokenTtl);
        RefreshToken replacement = RefreshToken.issue(
                user.getId(),
                stored.getFamilyId(),
                nextHash,
                now,
                refreshExpiresAt,
                sanitizeIp(clientIp),
                sanitizeUa(userAgent));
        refreshTokenRepository.save(replacement);

        return buildTokenResponse(user, nextRawRefresh, refreshExpiresAt, now);
    }

    @Transactional
    public void logout(CurrentUser currentUser, LogoutRequest request) {
        Instant now = clock.instant();
        String tokenHash = tokenHasher.sha256Hex(request.refreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (token.getUserId().equals(currentUser.userId()) && !token.isRevoked()) {
                token.revoke(now, null);
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public void logoutAll(CurrentUser currentUser) {
        refreshTokenRepository.revokeAllByUserId(currentUser.userId(), clock.instant());
    }

    @Transactional(readOnly = true)
    public MeResponse getMe(CurrentUser currentUser) {
        IdentityUser user = userRepository
                .findById(currentUser.userId())
                .orElseThrow(() -> new DomainException(IdentityErrors.userNotFound()));

        List<Role> assignedRoles = roleRepository.findByCodes(user.getRoles());
        List<String> sortedRoleCodes = assignedRoles.stream()
                .sorted(Comparator.comparingInt(Role::getPriority).reversed())
                .map(role -> role.getCode().name())
                .toList();

        Set<String> permissionUnion = assignedRoles.stream()
                .flatMap(role -> role.getPermissionCodes().stream())
                .collect(Collectors.toCollection(TreeSet::new));

        ActivePositionDto activePosition = null;
        long unreadNotifications = 0L;
        if (user.getEmployeeId() != null) {
            activePosition = humanResourcesLookup
                    .findActivePositionByEmployeeId(user.getEmployeeId())
                    .map(pos -> new ActivePositionDto(
                            pos.positionId(),
                            pos.companyId(),
                            pos.locationId(),
                            pos.contractTypeId(),
                            pos.managerId(),
                            pos.jobTitle(),
                            pos.department(),
                            pos.startAt(),
                            pos.endAt()))
                    .orElse(null);
            unreadNotifications = notificationLookup.countUnreadNotifications(user.getEmployeeId());
        }

        return new MeResponse(
                user.getId(),
                user.getEmployeeId(),
                user.getEmail(),
                user.isActive(),
                sortedRoleCodes,
                List.copyOf(permissionUnion),
                activePosition,
                unreadNotifications);
    }

    private AuthTokenResponse issueTokenPair(
            IdentityUser user, UUID familyId, Instant now, String clientIp, String userAgent) {
        String rawRefreshToken = tokenHasher.generateOpaqueRefreshToken();
        String refreshHash = tokenHasher.sha256Hex(rawRefreshToken);
        Instant refreshExpiresAt = now.plus(refreshTokenTtl);

        RefreshToken refreshToken = RefreshToken.issue(
                user.getId(),
                familyId,
                refreshHash,
                now,
                refreshExpiresAt,
                sanitizeIp(clientIp),
                sanitizeUa(userAgent));
        refreshTokenRepository.save(refreshToken);

        return buildTokenResponse(user, rawRefreshToken, refreshExpiresAt, now);
    }

    private AuthTokenResponse buildTokenResponse(
            IdentityUser user, String rawRefreshToken, Instant refreshExpiresAt, Instant now) {
        List<Role> assignedRoles = roleRepository.findByCodes(user.getRoles());
        Set<String> roleCodes =
                user.getRoles().stream().map(RoleCode::name).collect(Collectors.toCollection(TreeSet::new));
        Set<String> permissions = assignedRoles.stream()
                .flatMap(role -> role.getPermissionCodes().stream())
                .collect(Collectors.toCollection(TreeSet::new));

        JwtTokenProvider.GeneratedAccessToken access = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getEmployeeId(), user.getEmail(), roleCodes, permissions, now);

        return new AuthTokenResponse(
                access.token(),
                "Bearer",
                access.expiresInSeconds(),
                access.expiresAtUtc(),
                rawRefreshToken,
                refreshExpiresAt);
    }

    private static String sanitizeIp(String ip) {
        if (ip == null) {
            return null;
        }
        return ip.length() > 64 ? ip.substring(0, 64) : ip;
    }

    private static String sanitizeUa(String userAgent) {
        if (userAgent == null) {
            return null;
        }
        return userAgent.length() > 512 ? userAgent.substring(0, 512) : userAgent;
    }
}
