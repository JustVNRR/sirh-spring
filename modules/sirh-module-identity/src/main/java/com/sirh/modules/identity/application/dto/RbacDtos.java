package com.sirh.modules.identity.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RbacDtos {

    private RbacDtos() {}

    public record RoleResponse(UUID id, String code, String label, int priority) {}

    public record PermissionResponse(UUID id, String code, String module, String description) {}

    public record RolePermissionsResponse(
            UUID roleId, String roleCode, String roleLabel, int priority, List<String> permissions) {}

    public record UpdateRolePermissionsRequest(
            @NotNull Set<@NotBlank String> permissions) {}
}
