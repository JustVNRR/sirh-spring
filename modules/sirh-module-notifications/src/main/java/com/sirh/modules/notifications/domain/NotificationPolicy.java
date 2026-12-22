package com.sirh.modules.notifications.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public final class NotificationPolicy extends AuditableEntity {

    private final String eventType;
    private final NotificationCategory category;
    private final String displayName;
    private boolean enabled;
    private boolean inAppEnabled;
    private boolean emailEnabled;
    private String leadDaysCsv;
    private boolean notifySubjectEmployee;
    private String targetRoleCodesCsv;
    private final boolean supportsLeadDays;
    private final boolean supportsTargetRoles;

    private NotificationPolicy(
            UUID id,
            String eventType,
            NotificationCategory category,
            String displayName,
            boolean enabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            String leadDaysCsv,
            boolean notifySubjectEmployee,
            String targetRoleCodesCsv,
            boolean supportsLeadDays,
            boolean supportsTargetRoles,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.eventType = requireNonBlank(eventType, "eventType");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.displayName = requireNonBlank(displayName, "displayName");
        this.enabled = enabled;
        this.inAppEnabled = inAppEnabled;
        this.emailEnabled = emailEnabled;
        this.leadDaysCsv = leadDaysCsv == null ? "" : leadDaysCsv;
        this.notifySubjectEmployee = notifySubjectEmployee;
        this.targetRoleCodesCsv = targetRoleCodesCsv == null ? "" : targetRoleCodesCsv;
        this.supportsLeadDays = supportsLeadDays;
        this.supportsTargetRoles = supportsTargetRoles;
    }

    public static NotificationPolicy create(
            String eventType,
            NotificationCategory category,
            String displayName,
            boolean enabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            Collection<Integer> leadDays,
            boolean notifySubjectEmployee,
            Collection<String> targetRoleCodes,
            boolean supportsLeadDays,
            boolean supportsTargetRoles) {
        NotificationPolicy policy = new NotificationPolicy(
                UuidV7Generator.nextId(),
                eventType,
                category,
                displayName,
                enabled,
                inAppEnabled,
                emailEnabled,
                "",
                notifySubjectEmployee,
                "",
                supportsLeadDays,
                supportsTargetRoles,
                null,
                null,
                null,
                null,
                0L);
        policy.update(enabled, inAppEnabled, emailEnabled, leadDays, notifySubjectEmployee, targetRoleCodes);
        return policy;
    }

    public static NotificationPolicy reconstitute(
            UUID id,
            String eventType,
            NotificationCategory category,
            String displayName,
            boolean enabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            String leadDaysCsv,
            boolean notifySubjectEmployee,
            String targetRoleCodesCsv,
            boolean supportsLeadDays,
            boolean supportsTargetRoles,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new NotificationPolicy(
                id,
                eventType,
                category,
                displayName,
                enabled,
                inAppEnabled,
                emailEnabled,
                leadDaysCsv,
                notifySubjectEmployee,
                targetRoleCodesCsv,
                supportsLeadDays,
                supportsTargetRoles,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void update(
            boolean enabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            Collection<Integer> leadDays,
            boolean notifySubjectEmployee,
            Collection<String> targetRoleCodes) {
        this.enabled = enabled;
        this.inAppEnabled = inAppEnabled;
        this.emailEnabled = emailEnabled;
        this.notifySubjectEmployee = notifySubjectEmployee;
        this.leadDaysCsv = normalizeLeadDaysCsv(leadDays);
        this.targetRoleCodesCsv = normalizeRoleCodesCsv(targetRoleCodes);
    }

    public List<Integer> getLeadDays() {
        if (leadDaysCsv == null || leadDaysCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(leadDaysCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    public List<String> getTargetRoleCodes() {
        if (targetRoleCodesCsv == null || targetRoleCodesCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(targetRoleCodesCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toUpperCase(Locale.ROOT))
                .distinct()
                .sorted()
                .toList();
    }

    public String getEventType() {
        return eventType;
    }

    public NotificationCategory getCategory() {
        return category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isInAppEnabled() {
        return inAppEnabled;
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public String getLeadDaysCsv() {
        return leadDaysCsv;
    }

    public boolean isNotifySubjectEmployee() {
        return notifySubjectEmployee;
    }

    public String getTargetRoleCodesCsv() {
        return targetRoleCodesCsv;
    }

    public boolean isSupportsLeadDays() {
        return supportsLeadDays;
    }

    public boolean isSupportsTargetRoles() {
        return supportsTargetRoles;
    }

    private static String normalizeLeadDaysCsv(Collection<Integer> leadDays) {
        if (leadDays == null || leadDays.isEmpty()) {
            return "";
        }
        return leadDays.stream()
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private static String normalizeRoleCodesCsv(Collection<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return "";
        }
        return roleCodes.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
