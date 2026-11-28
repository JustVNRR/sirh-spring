package com.sirh.modules.identity.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.modules.identity.application.dto.RbacDtos.PermissionResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.RolePermissionsResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.RoleResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.UpdateRolePermissionsRequest;
import com.sirh.modules.identity.application.ports.PermissionRepository;
import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.domain.IdentityErrors;
import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class RolePermissionService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public RolePermissionService(RoleRepository roleRepository, PermissionRepository permissionRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAllOrderByPriorityAsc().stream()
                .map(role -> new RoleResponse(role.getId(), role.getCode().name(), role.getLabel(), role.getPriority()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return permissionRepository.findAllOrderByModuleAndCode().stream()
                .map(p -> new PermissionResponse(p.getId(), p.getCode(), p.getModule(), p.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RolePermissionsResponse getRolePermissions(UUID roleId) {
        Role role = roleRepository
                .findById(roleId)
                .orElseThrow(() -> new DomainException(IdentityErrors.roleNotFound()));
        return toRolePermissionsResponse(role);
    }

    @Transactional
    public RolePermissionsResponse updateRolePermissions(
            UUID roleId, UpdateRolePermissionsRequest request, CurrentUser actor) {
        Role targetRole = roleRepository
                .findById(roleId)
                .orElseThrow(() -> new DomainException(IdentityErrors.roleNotFound()));

        // Anti-escalation rule (ADR-03): ADMIN cannot modify SUPER_ADMIN role permissions
        if (targetRole.getCode() == RoleCode.SUPER_ADMIN && !actor.hasRole(RoleCode.SUPER_ADMIN.name())) {
            throw new DomainException(IdentityErrors.superAdminEscalationForbidden());
        }

        Set<String> requestedCodes = request.permissions().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());

        if (!requestedCodes.isEmpty()) {
            Set<String> existingCodes = permissionRepository.findExistingCodes(requestedCodes);
            Set<String> unknownCodes = requestedCodes.stream()
                    .filter(code -> !existingCodes.contains(code))
                    .collect(Collectors.toCollection(TreeSet::new));
            if (!unknownCodes.isEmpty()) {
                throw new DomainException(IdentityErrors.unknownPermissions(String.join(", ", unknownCodes)));
            }
        }

        targetRole.replacePermissions(requestedCodes);
        Role saved = roleRepository.save(targetRole);
        return toRolePermissionsResponse(saved);
    }

    private static RolePermissionsResponse toRolePermissionsResponse(Role role) {
        List<String> sortedPermissions = role.getPermissionCodes().stream().sorted().toList();
        return new RolePermissionsResponse(
                role.getId(), role.getCode().name(), role.getLabel(), role.getPriority(), sortedPermissions);
    }
}
