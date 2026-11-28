package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.DomainError;

public final class IdentityErrors {

    private IdentityErrors() {}

    public static DomainError invalidCredentials() {
        return DomainError.unauthorized("auth.invalid_credentials", "Invalid email or password.");
    }

    public static DomainError accountLocked() {
        return DomainError.locked(
                "auth.account_locked",
                "Account is temporarily locked due to too many failed login attempts. Please try again later.");
    }

    public static DomainError invalidRefreshToken() {
        return DomainError.unauthorized("auth.invalid_refresh_token", "Refresh token is invalid, expired, or revoked.");
    }

    public static DomainError refreshTokenReuseDetected() {
        return DomainError.unauthorized(
                "auth.refresh_token_reused",
                "Refresh token reuse detected. All sessions in this token family have been revoked.");
    }

    public static DomainError invalidCurrentPassword() {
        return DomainError.validation("auth.invalid_current_password", "Current password is incorrect.");
    }

    public static DomainError invalidResetOtp() {
        return DomainError.validation("auth.invalid_reset_otp", "Invalid or expired password reset verification code.");
    }

    public static DomainError roleNotFound() {
        return DomainError.notFound("identity.role_not_found", "Requested role was not found.");
    }

    public static DomainError unknownPermissions(String details) {
        return DomainError.validation("identity.unknown_permissions", "Unknown permission codes: " + details);
    }

    public static DomainError superAdminEscalationForbidden() {
        return DomainError.forbidden(
                "identity.super_admin_escalation_forbidden",
                "Only SUPER_ADMIN can modify SUPER_ADMIN role permissions or manage privileged accounts.");
    }

    public static DomainError privilegedAccountEscalationForbidden() {
        return DomainError.forbidden(
                "identity.privileged_escalation_forbidden",
                "Insufficient privileges to assign, modify, or toggle ADMIN/SUPER_ADMIN roles.");
    }

    public static DomainError emailAlreadyExists() {
        return DomainError.conflict("identity.email_exists", "An account with this email address already exists.");
    }

    public static DomainError userNotFound() {
        return DomainError.notFound("identity.user_not_found", "User account was not found.");
    }
}
