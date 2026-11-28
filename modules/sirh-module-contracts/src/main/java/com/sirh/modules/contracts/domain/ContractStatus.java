package com.sirh.modules.contracts.domain;

import java.util.Locale;

public enum ContractStatus {
    DRAFT,
    PENDING_SIGNATURE,
    SIGNED,
    ARCHIVED;

    public static ContractStatus fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Contract status must not be blank");
        }
        String normalized = raw.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "DRAFT" -> DRAFT;
            case "PENDING_SIGNATURE", "PENDINGSIGNATURE" -> PENDING_SIGNATURE;
            case "SIGNED" -> SIGNED;
            case "ARCHIVED" -> ARCHIVED;
            default -> throw new IllegalArgumentException("Unknown contract status: " + raw);
        };
    }
}
