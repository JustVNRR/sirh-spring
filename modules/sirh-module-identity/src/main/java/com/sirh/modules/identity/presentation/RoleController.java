package com.sirh.modules.identity.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.modules.identity.application.dto.RbacDtos.PermissionResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.RolePermissionsResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.RoleResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.UpdateRolePermissionsRequest;
import com.sirh.modules.identity.application.service.RolePermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Roles & Permissions", description = "RBAC system roles and business permissions administration")
public class RoleController {

    private final RolePermissionService rolePermissionService;
    private final CurrentUserProvider currentUserProvider;

    public RoleController(RolePermissionService rolePermissionService, CurrentUserProvider currentUserProvider) {
        this.rolePermissionService = rolePermissionService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('roles:read')")
    @Operation(summary = "List all system roles ordered by priority")
    public ResponseEntity<List<RoleResponse>> listRoles() {
        return ResponseEntity.ok(rolePermissionService.listRoles());
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('roles:read')")
    @Operation(summary = "List the full catalog of SIRH business permissions")
    public ResponseEntity<List<PermissionResponse>> listPermissions() {
        return ResponseEntity.ok(rolePermissionService.listPermissions());
    }

    @GetMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('roles:read')")
    @Operation(summary = "Get permissions assigned to a specific role")
    public ResponseEntity<RolePermissionsResponse> getRolePermissions(@PathVariable UUID id) {
        return ResponseEntity.ok(rolePermissionService.getRolePermissions(id));
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('roles:manage-permissions')")
    @Operation(summary = "Replace permissions assigned to a role (SUPER_ADMIN protected against privilege escalation)")
    public ResponseEntity<RolePermissionsResponse> updateRolePermissions(
            @PathVariable UUID id, @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return ResponseEntity.ok(
                rolePermissionService.updateRolePermissions(id, request, currentUserProvider.requireCurrentUser()));
    }
}
