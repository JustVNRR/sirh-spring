package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sirh.modules.health.application.dto.HealthDtos.DailyReminderSummary;
import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class HealthAndNotificationsIT extends AbstractIntegrationTest {

    private static final String DEMO_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000003";
    private static final byte[] VALID_PDF_BYTES =
            "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private DailyRegulatoryReminderService dailyRegulatoryReminderService;

    @Test
    void medicalVisitsAbacSecrecySchedulerIdempotencyAndNotificationsLifecycle() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        Instant upcomingVisitDate = Instant.now().plus(2, ChronoUnit.DAYS);
        MockMultipartFile convocation =
                new MockMultipartFile("convocationFile", "convocation.pdf", "application/pdf", VALID_PDF_BYTES);

        // 1. Create without convocation -> 400
        mockMvc.perform(multipart("/api/v1/medical-visits")
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("visitType", "PERIODIC")
                        .param("scheduledAtUtc", upcomingVisitDate.toString())
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isBadRequest());

        // 2. Create with convocation -> 201
        MvcResult visitRes = mockMvc.perform(multipart("/api/v1/medical-visits")
                        .file(convocation)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("visitType", "PERIODIC")
                        .param("scheduledAtUtc", upcomingVisitDate.toString())
                        .param("location", "Centre Santé Paris 8")
                        .param("doctorName", "Dr. Laurent")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.convocation.originalFileName").value("convocation.pdf"))
                .andReturn();
        String visitId = objectMapper
                .readTree(visitRes.getResponse().getContentAsString())
                .get("id")
                .asString();
        long rowVersion = objectMapper
                .readTree(visitRes.getResponse().getContentAsString())
                .get("rowVersion")
                .asLong();

        // 3. ABAC Medical Secrecy: Manager -> 403, Self -> 200 & encrypted file download OK
        mockMvc.perform(get("/api/v1/medical-visits/" + visitId).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/medical-visits/" + visitId + "/convocation-file")
                        .header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/medical-visits/" + visitId + "/convocation-file")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mockMvc.perform(get("/api/v1/medical-visits/" + visitId + "/report-file")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNotFound());

        // 4. Upload RQTH expiring in 5 days (J-7 window) via HR endpoint to verify cross-module scheduler
        MockMultipartFile rqthPdf = new MockMultipartFile("file", "rqth.pdf", "application/pdf", VALID_PDF_BYTES);
        mockMvc.perform(multipart("/api/v1/employee-documents")
                        .file(rqthPdf)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("category", "PERSONAL_FILE")
                        .param("documentType", "RQTH_CERTIFICATE")
                        .param("title", "RQTH Bientôt Expiré")
                        .param("rqthExpiryDate", LocalDate.now().plusDays(5).toString())
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated());

        // 5. Run daily reminder job -> 1st run sends visit + J-7 RQTH alerts; 2nd run is strictly idempotent (0)
        DailyReminderSummary firstRun = dailyRegulatoryReminderService.runDailyChecks();
        assertThat(firstRun.medicalVisitRemindersSent()).isGreaterThanOrEqualTo(1);
        assertThat(firstRun.document7DayRemindersSent()).isGreaterThanOrEqualTo(1);

        DailyReminderSummary secondRun = dailyRegulatoryReminderService.runDailyChecks();
        assertThat(secondRun.medicalVisitRemindersSent()).isZero();
        assertThat(secondRun.document7DayRemindersSent()).isZero();
        assertThat(secondRun.document30DayRemindersSent()).isZero();

        // 6. Verify /api/v1/auth/me reflects real unread notification count + /api/v1/notifications lifecycle
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadNotificationsCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        MvcResult notifListRes = mockMvc.perform(get("/api/v1/notifications")
                        .param("isRead", "false")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andReturn();
        String firstNotifId = objectMapper
                .readTree(notifListRes.getResponse().getContentAsString())
                .get("items")
                .get(0)
                .get("id")
                .asString();

        // Manager cannot mark or delete Employee's notification -> 403
        mockMvc.perform(patch("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/notifications/" + firstNotifId).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // Employee marks one read, marks all read, verifies unread-count == 0, then deletes one
        mockMvc.perform(patch("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/notifications/read-all").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
        mockMvc.perform(delete("/api/v1/notifications/" + firstNotifId)
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNoContent());

        // 7. Optimistic locking on PUT + attach medical report + cleanup DELETE
        MockMultipartFile report =
                new MockMultipartFile("reportFile", "rapport.pdf", "application/pdf", VALID_PDF_BYTES);
        mockMvc.perform(multipart("/api/v1/medical-visits/" + visitId)
                        .file(report)
                        .with(req -> {
                            req.setMethod("PUT");
                            return req;
                        })
                        .param("visitType", "PERIODIC")
                        .param("scheduledAtUtc", upcomingVisitDate.toString())
                        .param("carriedOut", "true")
                        .param("rowVersion", String.valueOf(rowVersion + 99))
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/medical-visits/" + visitId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }
}
