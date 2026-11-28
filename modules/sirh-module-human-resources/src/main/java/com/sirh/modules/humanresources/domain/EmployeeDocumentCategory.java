package com.sirh.modules.humanresources.domain;

import java.util.Locale;

public enum EmployeeDocumentCategory {
    PERSONAL_FILE(false),
    PERSONAL_EVENTS(false),
    CONTRACTUAL_ELEMENTS(false),
    DISCIPLINARY(true),
    DEPARTURE(true),
    INTEGRATION(false);

    private final boolean sensitive;

    EmployeeDocumentCategory(boolean sensitive) {
        this.sensitive = sensitive;
    }

    public boolean isSensitive() {
        return sensitive;
    }

    public static EmployeeDocumentCategory fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Document category must not be blank");
        }
        String normalized = raw.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "PERSONAL_FILE", "PERSONALFILE" -> PERSONAL_FILE;
            case "PERSONAL_EVENTS", "PERSONALEVENTS" -> PERSONAL_EVENTS;
            case "CONTRACTUAL_ELEMENTS", "CONTRACTUALELEMENTS" -> CONTRACTUAL_ELEMENTS;
            case "DISCIPLINARY" -> DISCIPLINARY;
            case "DEPARTURE" -> DEPARTURE;
            case "INTEGRATION" -> INTEGRATION;
            default -> throw new IllegalArgumentException("Unknown employee document category: " + raw);
        };
    }
}
