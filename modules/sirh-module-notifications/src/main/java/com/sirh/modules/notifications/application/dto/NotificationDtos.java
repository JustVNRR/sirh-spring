package com.sirh.modules.notifications.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.sirh.modules.notifications.domain.NotificationCategory;
import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {}

    public record NotificationDto(
            UUID id,
            UUID recipientEmployeeId,
            NotificationCategory category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            @JsonProperty("isRead") boolean isRead,
            Instant readAtUtc,
            boolean emailSent,
            Instant createdAtUtc) {}

    public record UnreadCountDto(long unreadCount) {}

    public record EmailRetryRunSummary(int processed, int succeeded, int failed) {}
}
