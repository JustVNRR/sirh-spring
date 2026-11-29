package com.sirh.modules.identity.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.modules.identity.application.dto.AuthDtos.AuthTokenResponse;
import com.sirh.modules.identity.application.dto.AuthDtos.ChangePasswordRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.ForgotPasswordRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.LoginRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.LogoutRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.MeResponse;
import com.sirh.modules.identity.application.dto.AuthDtos.RefreshRequest;
import com.sirh.modules.identity.application.dto.AuthDtos.ResetPasswordRequest;
import com.sirh.modules.identity.application.service.AuthService;
import com.sirh.modules.identity.application.service.PasswordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(
        name = "Authentication",
        description = "JWT authentication, refresh token rotation, sessions, and password recovery")
public class AuthController {

    private final AuthService authService;
    private final PasswordService passwordService;
    private final CurrentUserProvider currentUserProvider;

    public AuthController(
            AuthService authService, PasswordService passwordService, CurrentUserProvider currentUserProvider) {
        this.authService = authService;
        this.passwordService = passwordService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password to obtain JWT access token and opaque refresh token")
    public ResponseEntity<AuthTokenResponse> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        AuthTokenResponse response =
                authService.login(request, resolveClientIp(httpRequest), httpRequest.getHeader("User-Agent"));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and detect token reuse across the session family")
    public ResponseEntity<AuthTokenResponse> refresh(
            @Valid @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
        AuthTokenResponse response =
                authService.refresh(request, resolveClientIp(httpRequest), httpRequest.getHeader("User-Agent"));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Revoke the supplied refresh token")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(currentUserProvider.requireCurrentUser(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout-all")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Revoke all active refresh token sessions for the current user")
    public ResponseEntity<Void> logoutAll() {
        authService.logoutAll(currentUserProvider.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary =
                    "Get current authenticated profile, roles, computed permissions, active position, and unread notifications")
    public ResponseEntity<MeResponse> me() {
        return ResponseEntity.ok(authService.getMe(currentUserProvider.requireCurrentUser()));
    }

    @PostMapping("/password/change")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Change current user password and revoke all active refresh sessions")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        passwordService.changePassword(currentUserProvider.requireCurrentUser(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/forgot")
    @Operation(summary = "Request a 6-digit password reset OTP via email (always returns 202 Accepted)")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordService.requestPasswordReset(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    @PostMapping("/password/reset")
    @Operation(summary = "Reset password using the 6-digit OTP and revoke all active refresh sessions")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
