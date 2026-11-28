package com.sirh.buildingblocks.application;

import java.util.Set;
import java.util.UUID;

public record CurrentUser(
        UUID userId,
        UUID employeeId,
        String email,
        Set<String> roles,
        Set<String> permissions) {

    public CurrentUser {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
    }

    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    public boolean hasRole(String roleCode) {
        return roles.contains(roleCode);
    }
}
