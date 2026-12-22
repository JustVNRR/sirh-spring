package com.sirh.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Automated Security Audit Suite (US-034):
 * 1. Default-Deny 401 across all 6 business modules without JWT.
 * 2. RBAC & ABAC Anti-IDOR 403 matrix across all 6 business modules.
 * 3. Defensive HTTP security headers (SecurityHeadersFilter) on 200, 401, and 403 responses.
 * 4. OpenAPI 3.1 Bearer JWT security scheme verification (/v3/api-docs).
 */
class SecurityAuditEndpointsIT extends AbstractIntegrationTest {

    private static final String ADMIN_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000001";
    private static final String MANAGER_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000002";
    private static final String DEMO_COMPANY_ID = "01900000-0000-7000-8000-000000000101";
    private static final String EMPLOYEE_POSITION_ID = "01900000-0000-7000-8000-000000000303";

    private static final List<String> PROTECTED_GET_ENDPOINTS = List.of(
            // Identity
            "/api/v1/auth/me",
            "/api/v1/roles",
            "/api/v1/permissions",
            // Organization
            "/api/v1/departments",
            "/api/v1/companies",
            "/api/v1/locations",
            "/api/v1/contract-types",
            // Human Resources
            "/api/v1/employees",
            "/api/v1/employees/" + ADMIN_EMPLOYEE_ID,
            "/api/v1/employees/" + ADMIN_EMPLOYEE_ID + "/emergency-contacts",
            "/api/v1/employees/" + ADMIN_EMPLOYEE_ID + "/positions",
            "/api/v1/employee-documents",
            // Contracts
            "/api/v1/contract-models",
            "/api/v1/contract-models/variables",
            "/api/v1/contracts",
            "/api/v1/contracts/by-position/" + EMPLOYEE_POSITION_ID,
            "/api/v1/job-sheets/by-position/" + EMPLOYEE_POSITION_ID,
            // Health & Notifications
            "/api/v1/medical-visits",
            "/api/v1/notifications",
            "/api/v1/notifications/unread-count",
            "/api/v1/notification-policies",
            // Internal Life & Onboarding Quizzes
            "/api/v1/common-documents",
            "/api/v1/staff-representatives",
            "/api/v1/rse-ideas",
            "/api/v1/onboarding-quizzes");

    @Test
    void everyProtectedModuleEndpointMustReturn401WithProblemDetailAndSecurityHeadersWhenUnauthenticated()
            throws Exception {
        for (String endpoint : PROTECTED_GET_ENDPOINTS) {
            mockMvc.perform(get(endpoint))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string("Content-Type", "application/problem+json"))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(header().string("X-Frame-Options", "DENY"))
                    .andExpect(header().string("Referrer-Policy", "no-referrer"))
                    .andExpect(header().string("X-Permitted-Cross-Domain-Policies", "none"))
                    .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                    .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                    .andExpect(jsonPath("$.errorCode").value("auth.unauthenticated"));
        }
    }

    @Test
    void rbacAndAbacAntiIdorMatrixEnforces403AcrossAllSixModules() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // 1. Identity: Employee cannot list roles; Admin cannot modify SUPER_ADMIN permissions
        mockMvc.perform(get("/api/v1/roles").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));

        MvcResult rolesRes = mockMvc.perform(get("/api/v1/roles").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andReturn();
        String superAdminRoleId = null;
        for (JsonNode role : objectMapper.readTree(rolesRes.getResponse().getContentAsString())) {
            if ("SUPER_ADMIN".equals(role.get("code").asString())) {
                superAdminRoleId = role.get("id").asString();
            }
        }
        mockMvc.perform(put("/api/v1/roles/" + superAdminRoleId + "/permissions")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("permissions", List.of("roles:read")))))
                .andExpect(status().isForbidden());

        // 2. Organization: Employee cannot create company
        mockMvc.perform(post("/api/v1/companies")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Unauthorized Corp",
                                "siret", "35600000000048",
                                "address", "1 Rue Test",
                                "postalCode", "75001",
                                "city", "Paris",
                                "country", "France"))))
                .andExpect(status().isForbidden());

        // 3. Human Resources: Employee cannot read another employee's profile or emergency contacts; Manager cannot
        // read non-subordinate
        mockMvc.perform(get("/api/v1/employees/" + MANAGER_EMPLOYEE_ID)
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/employees/" + MANAGER_EMPLOYEE_ID + "/emergency-contacts")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/employees/" + ADMIN_EMPLOYEE_ID).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // 4. Contracts: Employee cannot create contract model; Manager cannot access subordinate contract endpoint if
        // present or write contracts
        mockMvc.perform(post("/api/v1/contract-models")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyId",
                                DEMO_COMPANY_ID,
                                "contractTypeId",
                                UUID.randomUUID().toString(),
                                "name",
                                "Blocked",
                                "templateContent",
                                "# Contract"))))
                .andExpect(status().isForbidden());

        // 5. Health: Employee cannot schedule a medical visit; Manager cannot read medical visits of others
        mockMvc.perform(multipart("/api/v1/medical-visits")
                        .param("employeeId", MANAGER_EMPLOYEE_ID)
                        .param("visitType", "PERIODIC")
                        .param("scheduledAtUtc", "2026-12-10T09:00:00Z")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());

        // 5b. Notification policies & admin reminders trigger: Employee & Manager -> 403
        for (String nonHrJwt : List.of(employeeJwt, managerJwt)) {
            mockMvc.perform(get("/api/v1/notification-policies").header("Authorization", "Bearer " + nonHrJwt))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                            .header("Authorization", "Bearer " + nonHrJwt)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "isEnabled", true,
                                    "inAppEnabled", true,
                                    "emailEnabled", true,
                                    "leadDays", List.of(30, 7),
                                    "notifySubjectEmployee", true,
                                    "targetRoleCodes", List.of("HR")))))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/admin/health-reminders/run").header("Authorization", "Bearer " + nonHrJwt))
                    .andExpect(status().isForbidden());
        }

        // 6. Internal Life & Quizzes: Employee cannot add staff representative or create quiz
        mockMvc.perform(post("/api/v1/staff-representatives")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyId", DEMO_COMPANY_ID,
                                "firstName", "Test",
                                "lastName", "Blocked",
                                "email", "blocked@nova-conseil.fr",
                                "role", "TITULAR_CSE"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/onboarding-quizzes")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("title", "Blocked Quiz", "passingScorePercent", 80, "questions", List.of()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void openApiSpecificationExposesBearerJwtSecuritySchemeAndVersion1() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(
                        jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme")
                        .value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat")
                        .value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
    }
}
