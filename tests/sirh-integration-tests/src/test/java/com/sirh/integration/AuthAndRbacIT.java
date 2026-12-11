package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

class AuthAndRbacIT extends AbstractIntegrationTest {

    private static final Pattern OTP_PATTERN = Pattern.compile("\\b(\\d{6})\\b");

    @Test
    void fullAuthLifecycleRefreshReuseTheftDetectionAndMeEndpoint() throws Exception {
        // 1. Login seeded admin
        JsonNode login = login("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String accessToken = login.get("accessToken").asString();
        String refreshToken1 = login.get("refreshToken").asString();

        // 2. Call /api/v1/auth/me
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin.rh@nova-conseil.fr"))
                .andExpect(jsonPath("$.roles").isArray())
                .andExpect(jsonPath("$.permissions").isArray())
                .andExpect(jsonPath("$.unreadNotificationsCount").isNumber());

        // 3. Rotate refresh token -> refreshToken2
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken1))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode rotated = objectMapper.readTree(refreshRes.getResponse().getContentAsString());
        String refreshToken2 = rotated.get("refreshToken").asString();
        assertThat(refreshToken2).isNotEqualTo(refreshToken1);

        // 4. Replay already-rotated refreshToken1 -> 401 + revokes entire family
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken1))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("auth.refresh_token_reused"));

        // 5. Legitimate refreshToken2 must now ALSO be revoked because the family was compromised
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken2))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void forgotAndResetPasswordWithOtpShouldRevokeSessionsAndAllowNewLogin() throws Exception {
        JsonNode initialLogin = login("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String oldRefresh = initialLogin.get("refreshToken").asString();

        mockMvc.perform(post("/api/v1/auth/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "manager.rh@nova-conseil.fr"))))
                .andExpect(status().isAccepted());

        assertThat(capturingEmailService.getSent()).hasSize(1);
        Matcher matcher =
                OTP_PATTERN.matcher(capturingEmailService.getSent().get(0).textBody());
        assertThat(matcher.find()).isTrue();
        String otp = matcher.group(1);

        // Reset password with captured OTP
        mockMvc.perform(post("/api/v1/auth/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "manager.rh@nova-conseil.fr",
                                "otpCode", otp,
                                "newPassword", "SirhResetPass1!"))))
                .andExpect(status().isNoContent());

        // Old refresh token is revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefresh))))
                .andExpect(status().isUnauthorized());

        // Restore demo password via authenticated /password/change so other tests stay deterministic
        JsonNode newLogin = login("manager.rh@nova-conseil.fr", "SirhResetPass1!");
        mockMvc.perform(post("/api/v1/auth/password/change")
                        .header(
                                "Authorization",
                                "Bearer " + newLogin.get("accessToken").asString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "SirhResetPass1!",
                                "newPassword", "SirhDemo123!"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void rbacEndpointsShouldEnforcePermissionsAndSuperAdminAntiEscalation() throws Exception {
        String employeeJwt = login("employe.rh@nova-conseil.fr", "SirhDemo123!")
                .get("accessToken")
                .asString();
        String adminJwt = login("admin.rh@nova-conseil.fr", "SirhDemo123!")
                .get("accessToken")
                .asString();

        // Regular employee cannot list roles (403)
        mockMvc.perform(get("/api/v1/roles").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());

        // Admin lists all 8 roles sorted by priority
        MvcResult rolesRes = mockMvc.perform(get("/api/v1/roles").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].code").value("UNKNOWN"))
                .andExpect(jsonPath("$[7].code").value("SUPER_ADMIN"))
                .andReturn();

        JsonNode rolesArray = objectMapper.readTree(rolesRes.getResponse().getContentAsString());
        String superAdminRoleId = rolesArray.get(7).get("id").asString();

        // Admin lists full permission catalog
        mockMvc.perform(get("/api/v1/permissions").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(56));

        // Admin CANNOT modify SUPER_ADMIN role permissions (403 anti-escalation)
        mockMvc.perform(put("/api/v1/roles/" + superAdminRoleId + "/permissions")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("permissions", new String[] {"roles:read"}))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("identity.super_admin_escalation_forbidden"));
    }

    @Test
    void authRateLimitFilterShouldReturn429ProblemDetailWhenExceeded() throws Exception {
        String payload =
                objectMapper.writeValueAsString(Map.of("email", "nobody@nova-conseil.fr", "password", "BadPass123!"));

        for (int i = 0; i < 15; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", "198.51.100.42")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "198.51.100.42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.errorCode").value("auth.rate_limit_exceeded"));
    }

    private JsonNode login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
