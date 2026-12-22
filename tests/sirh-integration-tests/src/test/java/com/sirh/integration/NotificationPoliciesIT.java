package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

class NotificationPoliciesIT extends AbstractIntegrationTest {

    private static final String DEMO_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000003";
    private static final byte[] VALID_PDF_BYTES =
            "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Test
    void policiesCrudValidationEmailOnlyAndDynamicThresholdTriggerEndToEnd() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // 1. List seeded policies sorted by eventType
        MvcResult listRes = mockMvc.perform(
                        get("/api/v1/notification-policies").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].eventType").value("medicalVisitReminder"))
                .andExpect(jsonPath("$[1].eventType").value("residentPermitExpiryAlert"))
                .andExpect(jsonPath("$[2].eventType").value("rqthExpiryAlert"))
                .andExpect(jsonPath("$[3].eventType").value("rseIdeaStatusChanged"))
                .andExpect(jsonPath("$[2].isEnabled").value(true))
                .andExpect(jsonPath("$[2].inAppEnabled").value(true))
                .andExpect(jsonPath("$[2].emailEnabled").value(true))
                .andExpect(jsonPath("$[2].leadDays[0]").value(30))
                .andExpect(jsonPath("$[2].leadDays[1]").value(7))
                .andExpect(jsonPath("$[2].targetRoleCodes[0]").value("HR"))
                .andExpect(jsonPath("$[2].rowVersion").isString())
                .andReturn();

        JsonNode policies = objectMapper.readTree(listRes.getResponse().getContentAsString());
        String rqthVersion = policies.get(2).get("rowVersion").asString();
        String rseVersion = policies.get(3).get("rowVersion").asString();

        // 2. Unknown eventType -> 404
        mockMvc.perform(get("/api/v1/notification-policies/doesNotExist").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNotFound());

        // 3. Validation rules -> 400 / 409
        // No delivery channel
        mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isEnabled", true,
                                "inAppEnabled", false,
                                "emailEnabled", false,
                                "leadDays", List.of(30),
                                "notifySubjectEmployee", true,
                                "targetRoleCodes", List.of("HR"),
                                "rowVersion", rqthVersion))))
                .andExpect(status().isBadRequest());

        // Unknown role code
        mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isEnabled", true,
                                "inAppEnabled", true,
                                "emailEnabled", true,
                                "leadDays", List.of(30),
                                "notifySubjectEmployee", true,
                                "targetRoleCodes", List.of("NON_EXISTENT_ROLE"),
                                "rowVersion", rqthVersion))))
                .andExpect(status().isBadRequest());

        // leadDays on non-lead-days policy
        mockMvc.perform(put("/api/v1/notification-policies/rseIdeaStatusChanged")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isEnabled", true,
                                "inAppEnabled", true,
                                "emailEnabled", false,
                                "leadDays", List.of(3),
                                "notifySubjectEmployee", true,
                                "targetRoleCodes", List.of(),
                                "rowVersion", rseVersion))))
                .andExpect(status().isBadRequest());

        // Malformed rowVersion -> 400
        mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isEnabled", true,
                                "inAppEnabled", true,
                                "emailEnabled", true,
                                "leadDays", List.of(30),
                                "notifySubjectEmployee", true,
                                "targetRoleCodes", List.of("HR"),
                                "rowVersion", "invalid-version"))))
                .andExpect(status().isBadRequest());

        // Stale rowVersion -> 409
        mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isEnabled", true,
                                "inAppEnabled", true,
                                "emailEnabled", true,
                                "leadDays", List.of(30),
                                "notifySubjectEmployee", true,
                                "targetRoleCodes", List.of("HR"),
                                "rowVersion", "999"))))
                .andExpect(status().isConflict());

        // 4. Configure rqthExpiryAlert as email-only with dynamic leadDays [45, 7, 45] & normalized roles ["hr",
        // "admin"]
        MvcResult updatedRes = mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isEnabled", true,
                                "inAppEnabled", false,
                                "emailEnabled", true,
                                "leadDays", List.of(7, 45, 45),
                                "notifySubjectEmployee", true,
                                "targetRoleCodes", List.of("hr", "admin"),
                                "rowVersion", rqthVersion))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inAppEnabled").value(false))
                .andExpect(jsonPath("$.emailEnabled").value(true))
                .andExpect(jsonPath("$.leadDays[0]").value(45))
                .andExpect(jsonPath("$.leadDays[1]").value(7))
                .andExpect(jsonPath("$.targetRoleCodes[0]").value("ADMIN"))
                .andExpect(jsonPath("$.targetRoleCodes[1]").value("HR"))
                .andReturn();
        String newRqthVersion = objectMapper
                .readTree(updatedRes.getResponse().getContentAsString())
                .get("rowVersion")
                .asString();

        try {
            // Snapshot employee's visible unread count before triggering email-only alert
            long unreadBefore = objectMapper
                    .readTree(mockMvc.perform(get("/api/v1/notifications/unread-count")
                                    .header("Authorization", "Bearer " + employeeJwt))
                            .andExpect(status().isOk())
                            .andReturn()
                            .getResponse()
                            .getContentAsString())
                    .get("unreadCount")
                    .asLong();

            // Upload RQTH expiring in 40 days (outside default 30j window, inside dynamic 45j window)
            MockMultipartFile rqthPdf = new MockMultipartFile("file", "rqth40.pdf", "application/pdf", VALID_PDF_BYTES);
            mockMvc.perform(multipart("/api/v1/employee-documents")
                            .file(rqthPdf)
                            .param("employeeId", DEMO_EMPLOYEE_ID)
                            .param("category", "PERSONAL_FILE")
                            .param("documentType", "RQTH_CERTIFICATE")
                            .param("title", "RQTH Dynamique 40j")
                            .param(
                                    "rqthExpiryDate",
                                    LocalDate.now().plusDays(40).toString())
                            .header("Authorization", "Bearer " + adminJwt))
                    .andExpect(status().isCreated());

            // Trigger via admin endpoint -> sends emails, keeps in-app unread count unchanged (email-only)
            MvcResult run1 = mockMvc.perform(
                            post("/api/v1/admin/health-reminders/run").header("Authorization", "Bearer " + adminJwt))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode run1Node = objectMapper.readTree(run1.getResponse().getContentAsString());
            assertThat(run1Node.get("documentExpiryAlertsSent").asInt()).isGreaterThanOrEqualTo(1);
            assertThat(run1Node.get("emailsSent").asInt()).isGreaterThanOrEqualTo(2);

            // Second run is strictly idempotent via reminder_dispatches
            mockMvc.perform(post("/api/v1/admin/health-reminders/run").header("Authorization", "Bearer " + adminJwt))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.documentExpiryAlertsSent").value(0))
                    .andExpect(jsonPath("$.notificationsCreated").value(0));

            // Email-only notifications are excluded from inbox, unread-count, and /auth/me
            mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + employeeJwt))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.unreadCount").value(unreadBefore));
            mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + employeeJwt))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.unreadNotificationsCount").value(unreadBefore));

            String hiddenNotifId = querySingleColumn(
                    "SELECT id FROM sirh_notifications.notifications WHERE recipient_employee_id = ? AND is_visible_in_app = FALSE ORDER BY created_at_utc DESC LIMIT 1",
                    DEMO_EMPLOYEE_ID);
            assertThat(hiddenNotifId).isNotBlank();

            mockMvc.perform(patch("/api/v1/notifications/" + hiddenNotifId + "/read")
                            .header("Authorization", "Bearer " + employeeJwt))
                    .andExpect(status().isNotFound());
            mockMvc.perform(delete("/api/v1/notifications/" + hiddenNotifId)
                            .header("Authorization", "Bearer " + employeeJwt))
                    .andExpect(status().isNotFound());
        } finally {
            // Restore default rqthExpiryAlert policy so other tests remain deterministic
            mockMvc.perform(put("/api/v1/notification-policies/rqthExpiryAlert")
                            .header("Authorization", "Bearer " + adminJwt)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "isEnabled", true,
                                    "inAppEnabled", true,
                                    "emailEnabled", true,
                                    "leadDays", List.of(30, 7),
                                    "notifySubjectEmployee", true,
                                    "targetRoleCodes", List.of("HR"),
                                    "rowVersion", newRqthVersion))))
                    .andExpect(status().isOk());
        }
    }

    private String querySingleColumn(String sql, String id) throws Exception {
        try (Connection conn = DriverManager.getConnection(
                        MARIADB.getJdbcUrl(), MARIADB.getUsername(), MARIADB.getPassword());
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}
