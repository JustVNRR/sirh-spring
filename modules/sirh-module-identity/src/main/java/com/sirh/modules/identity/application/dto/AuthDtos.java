package com.sirh.modules.identity.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password) {}

    public record AuthTokenResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            Instant accessTokenExpiresAtUtc,
            String refreshToken,
            Instant refreshTokenExpiresAtUtc) {}

    public record RefreshRequest(@NotBlank @Size(max = 512) String refreshToken) {}

    public record LogoutRequest(@NotBlank @Size(max = 512) String refreshToken) {}

    public record ChangePasswordRequest(
            @NotBlank @Size(max = 128) String currentPassword,
            @NotBlank @Size(min = 10, max = 128) String newPassword) {}

    public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {}

    public record ResetPasswordRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP code must be exactly 6 digits") String otpCode,
            @NotBlank @Size(min = 10, max = 128) String newPassword) {}

    public record ActivePositionDto(
            UUID positionId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            LocalDate startAt,
            LocalDate endAt) {}

    public record MeResponse(
            UUID userId,
            UUID employeeId,
            String email,
            boolean active,
            List<String> roles,
            List<String> permissions,
            ActivePositionDto activePosition,
            long unreadNotificationsCount) {}
}
