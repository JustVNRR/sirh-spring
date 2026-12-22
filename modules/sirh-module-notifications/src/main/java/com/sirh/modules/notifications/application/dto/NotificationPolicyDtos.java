package com.sirh.modules.notifications.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.sirh.modules.notifications.domain.NotificationCategory;
import java.time.Instant;
import java.util.List;

public final class NotificationPolicyDtos {

    private NotificationPolicyDtos() {}

    public record NotificationPolicyDto(
            String eventType,
            NotificationCategory category,
            String displayName,
            @JsonProperty("isEnabled") boolean isEnabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            List<Integer> leadDays,
            boolean notifySubjectEmployee,
            List<String> targetRoleCodes,
            boolean supportsLeadDays,
            boolean supportsTargetRoles,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record UpdateNotificationPolicyRequest(
            @JsonProperty("isEnabled") boolean isEnabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            List<Integer> leadDays,
            boolean notifySubjectEmployee,
            List<String> targetRoleCodes,
            String rowVersion) {}
}
