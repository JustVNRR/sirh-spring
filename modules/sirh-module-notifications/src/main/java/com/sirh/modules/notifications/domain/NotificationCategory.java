package com.sirh.modules.notifications.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum NotificationCategory {
    MEDICAL_VISIT_REMINDER("medicalVisitReminder"),
    DOCUMENT_EXPIRY_ALERT("documentExpiryAlert"),
    RSE_UPDATE("rseUpdate"),
    SYSTEM("system");

    private final String jsonValue;

    NotificationCategory(String jsonValue) {
        this.jsonValue = jsonValue;
    }

    @JsonValue
    public String getJsonValue() {
        return jsonValue;
    }

    @JsonCreator
    public static NotificationCategory fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Notification category must not be blank");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (NotificationCategory category : values()) {
            if (category.jsonValue.toLowerCase(Locale.ROOT).equals(normalized)
                    || category.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown notification category: " + raw);
    }
}
