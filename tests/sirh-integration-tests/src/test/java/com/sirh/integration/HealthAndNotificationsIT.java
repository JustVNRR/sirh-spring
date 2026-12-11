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

import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.buildingblocks.application.ports.NotificationCategories;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.NotificationPublishResult;
import com.sirh.buildingblocks.application.ports.NotificationPublisher.PublishNotificationItem;
import com.sirh.modules.health.application.dto.HealthDtos.DailyReminderSummary;
import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import com.sirh.modules.notifications.application.dto.NotificationDtos.EmailRetryRunSummary;
import com.sirh.modules.notifications.application.service.NotificationEmailRetryService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

class HealthAndNotificationsIT extends AbstractIntegrationTest {

    private static final String DEMO_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000003";
    private static final byte[] VALID_PDF_BYTES =
            "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private DailyRegulatoryReminderService dailyRegulatoryReminderService;

    @Autowired
    private NotificationPublisher notificationPublisher;

    @Autowired
    private NotificationEmailRetryService notificationEmailRetryService;

    @Autowired
    private DistributedJobLock distributedJobLock;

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
        assertThat(firstRun.notificationsCreated()).isGreaterThanOrEqualTo(2);
        assertThat(firstRun.emailsSent()).isGreaterThanOrEqualTo(2);

        DailyReminderSummary secondRun = dailyRegulatoryReminderService.runDailyChecks();
        assertThat(secondRun.medicalVisitRemindersSent()).isZero();
        assertThat(secondRun.document7DayRemindersSent()).isZero();
        assertThat(secondRun.document30DayRemindersSent()).isZero();

        // 6. Verify /api/v1/auth/me reflects real unread notification count + exact NotificationDto contract
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadNotificationsCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        // Category query param accepts camelCase and case-insensitive values; invalid returns 400
        mockMvc.perform(get("/api/v1/notifications")
                        .param("category", "documentExpiryAlert")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].category").value("documentExpiryAlert"))
                .andExpect(jsonPath("$.items[0].recipientEmployeeId").value(DEMO_EMPLOYEE_ID))
                .andExpect(jsonPath("$.items[0].referenceEntity").value("RqthCertificate"))
                .andExpect(jsonPath("$.items[0].subject").isString())
                .andExpect(jsonPath("$.items[0].content").isString())
                .andExpect(jsonPath("$.items[0].isRead").value(false))
                .andExpect(jsonPath("$.items[0].emailSent").value(true));

        mockMvc.perform(get("/api/v1/notifications")
                        .param("category", "MEDICAL_VISIT_REMINDER")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].category").value("medicalVisitReminder"))
                .andExpect(jsonPath("$.items[0].content")
                        .value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("UTC"))));

        mockMvc.perform(get("/api/v1/notifications")
                        .param("category", "unknownCategory")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isBadRequest());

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

        // 7. Optimistic locking on PUT + cleanup DELETE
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

    @Test
    void persistFirstAndEmailRetryRecoversAfterTransientSmtpOutage() throws Exception {
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");
        UUID employeeId = UUID.fromString(DEMO_EMPLOYEE_ID);
        UUID refId = UUID.randomUUID();

        // 1. Simulate SMTP failure during initial publish
        capturingEmailService.failWith(new IllegalStateException("Simulated SMTP outage"));
        NotificationPublishResult publishResult = notificationPublisher.publish(new PublishNotificationItem(
                employeeId,
                NotificationCategories.SYSTEM,
                "SystemAlert",
                refId,
                "Notification avec retry SMTP",
                "Cet e-mail doit être réessayé après reprise SMTP.",
                "employe.rh@nova-conseil.fr",
                true));
        assertThat(publishResult.notificationsCreated()).isEqualTo(1);
        assertThat(publishResult.emailsSent()).isZero();

        // Notification is persisted in-app despite SMTP failure, with emailSent=false
        MvcResult beforeRetryRes = mockMvc.perform(get("/api/v1/notifications")
                        .param("category", "system")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode createdNode = findNotificationByReferenceId(
                objectMapper
                        .readTree(beforeRetryRes.getResponse().getContentAsString())
                        .get("items"),
                refId.toString());
        assertThat(createdNode).isNotNull();
        assertThat(createdNode.get("emailSent").asBoolean()).isFalse();
        String notifId = createdNode.get("id").asString();

        // 2. Restore SMTP and run retry job
        capturingEmailService.clearFailure();
        EmailRetryRunSummary retrySummary = notificationEmailRetryService.runRetry();
        assertThat(retrySummary.succeeded()).isGreaterThanOrEqualTo(1);
        assertThat(capturingEmailService.getSent())
                .anySatisfy(email -> assertThat(email.subject()).isEqualTo("Notification avec retry SMTP"));

        // Verify notification now reflects emailSent=true
        MvcResult afterRetryRes = mockMvc.perform(get("/api/v1/notifications")
                        .param("category", "system")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode retriedNode = findNotificationByReferenceId(
                objectMapper
                        .readTree(afterRetryRes.getResponse().getContentAsString())
                        .get("items"),
                refId.toString());
        assertThat(retriedNode).isNotNull();
        assertThat(retriedNode.get("emailSent").asBoolean()).isTrue();

        // Cleanup
        mockMvc.perform(delete("/api/v1/notifications/" + notifId).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNoContent());
    }

    @Test
    void mariaDbDistributedJobLockPreventsConcurrentAcquisition() {
        String resource = "sirh:it:distributed-lock-test";
        Optional<DistributedJobLock.LockHandle> firstLock = distributedJobLock.tryAcquire(resource);
        assertThat(firstLock).isPresent();

        try {
            Optional<DistributedJobLock.LockHandle> secondLock = distributedJobLock.tryAcquire(resource);
            assertThat(secondLock).isEmpty();
        } finally {
            firstLock.get().close();
        }

        Optional<DistributedJobLock.LockHandle> reacquired = distributedJobLock.tryAcquire(resource);
        assertThat(reacquired).isPresent();
        reacquired.get().close();
    }

    private static JsonNode findNotificationByReferenceId(JsonNode items, String referenceId) {
        if (items == null || !items.isArray()) {
            return null;
        }
        for (JsonNode item : items) {
            if (item.hasNonNull("referenceId")
                    && referenceId.equals(item.get("referenceId").asString())) {
                return item;
            }
        }
        return null;
    }
}
