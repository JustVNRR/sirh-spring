package com.sirh.modules.notifications.domain;

import com.sirh.buildingblocks.domain.DomainError;

public final class NotificationErrors {

    private NotificationErrors() {}

    public static DomainError notificationNotFound() {
        return DomainError.notFound("notifications.not_found", "Notification not found");
    }

    public static DomainError notificationForbidden() {
        return DomainError.forbidden("notifications.forbidden", "You can only access or modify your own notifications");
    }

    public static DomainError invalidCategory(String raw) {
        return DomainError.validation("notifications.invalid_category", "Unknown notification category: " + raw);
    }

    public static DomainError policyNotFound(String eventType) {
        return DomainError.notFound(
                "notification_policies.not_found", "Notification policy '" + eventType + "' was not found.");
    }

    public static DomainError policyValidation(String code, String message) {
        return DomainError.validation(code, message);
    }

    public static DomainError policyVersionConflict() {
        return DomainError.conflict(
                "concurrency.conflict", "The resource was modified concurrently. Please refresh and retry.");
    }

    public static DomainError invalidRowVersion() {
        return DomainError.validation(
                "concurrency.invalid_row_version", "rowVersion must be a valid non-negative numeric version.");
    }
}
