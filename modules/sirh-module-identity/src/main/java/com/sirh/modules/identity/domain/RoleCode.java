package com.sirh.modules.identity.domain;

import java.util.Arrays;
import java.util.Optional;

public enum RoleCode {
    UNKNOWN("Inconnu", 0),
    APPRENTICE("Apprenti", 1),
    EMPLOYEE("Employe", 2),
    MANAGER("Manager", 3),
    CSE("CSE", 4),
    HR("RH", 5),
    ADMIN("Admin", 6),
    SUPER_ADMIN("Super admin", 7);

    private final String label;
    private final int priority;

    RoleCode(String label, int priority) {
        this.label = label;
        this.priority = priority;
    }

    public String getLabel() {
        return label;
    }

    public int getPriority() {
        return priority;
    }

    public boolean isPrivileged() {
        return this == ADMIN || this == SUPER_ADMIN;
    }

    public static Optional<RoleCode> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(role -> role.name().equalsIgnoreCase(code.trim()))
                .findFirst();
    }
}
