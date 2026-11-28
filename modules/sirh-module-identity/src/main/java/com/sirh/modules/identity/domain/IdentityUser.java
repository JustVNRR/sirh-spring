package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class IdentityUser extends AuditableEntity {

    public static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
    public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private UUID employeeId;
    private String email;
    private String passwordHash;
    private boolean active;
    private int failedLoginAttempts;
    private Instant lockoutEndUtc;
    private final Set<RoleCode> roles;

    public IdentityUser(
            UUID id,
            UUID employeeId,
            String email,
            String passwordHash,
            boolean active,
            int failedLoginAttempts,
            Instant lockoutEndUtc,
            Set<RoleCode> roles,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.employeeId = employeeId;
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.active = active;
        this.failedLoginAttempts = failedLoginAttempts;
        this.lockoutEndUtc = lockoutEndUtc;
        this.roles = new HashSet<>(roles == null ? Set.of() : roles);
    }

    public static IdentityUser create(UUID employeeId, String email, String passwordHash, Set<RoleCode> roles) {
        return new IdentityUser(
                UuidV7Generator.nextId(),
                employeeId,
                email,
                passwordHash,
                true,
                0,
                null,
                roles,
                null,
                null,
                null,
                null,
                0L);
    }

    public static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isLockedOut(Instant now) {
        return lockoutEndUtc != null && lockoutEndUtc.isAfter(now);
    }

    public void recordFailedLogin(Instant now) {
        if (lockoutEndUtc != null && !lockoutEndUtc.isAfter(now)) {
            this.failedLoginAttempts = 0;
            this.lockoutEndUtc = null;
        }
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= MAX_FAILED_LOGIN_ATTEMPTS) {
            this.lockoutEndUtc = now.plus(LOCKOUT_DURATION);
        }
    }

    public void recordSuccessfulLogin() {
        this.failedLoginAttempts = 0;
        this.lockoutEndUtc = null;
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
        this.failedLoginAttempts = 0;
        this.lockoutEndUtc = null;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
        this.failedLoginAttempts = 0;
        this.lockoutEndUtc = null;
    }

    public void replaceRoles(Set<RoleCode> newRoles) {
        this.roles.clear();
        if (newRoles != null) {
            this.roles.addAll(newRoles);
        }
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(UUID employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return active;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public Instant getLockoutEndUtc() {
        return lockoutEndUtc;
    }

    public Set<RoleCode> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public boolean hasPrivilegedRole() {
        return roles.stream().anyMatch(RoleCode::isPrivileged);
    }
}
