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
}
