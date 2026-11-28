package com.sirh.modules.health.application.dto;

import com.sirh.modules.health.domain.MedicalVisitType;
import com.sirh.modules.health.domain.NotificationCategory;
import java.time.Instant;
import java.util.UUID;

public final class HealthDtos {

    private HealthDtos() {}

    public record AttachmentMetadata(
            String originalFileName, String contentType, long sizeBytes, String sha256Hash) {}

    public record MedicalVisitResponse(
            UUID id,
            UUID employeeId,
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes,
            AttachmentMetadata convocation,
            AttachmentMetadata report,
            Instant reminderSentAtUtc,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            long rowVersion) {}

    public record DownloadedHealthFile(String fileName, String contentType, byte[] content) {}

    public record NotificationResponse(
            UUID id,
            UUID employeeId,
            NotificationCategory category,
            String title,
            String message,
            UUID referenceId,
            boolean read,
            Instant readAtUtc,
            Instant createdAtUtc) {}

    public record UnreadCountResponse(long unreadCount) {}

    public record DailyReminderSummary(
            int medicalVisitRemindersSent, int document30DayRemindersSent, int document7DayRemindersSent) {}
}
