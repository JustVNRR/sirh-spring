package com.sirh.modules.identity.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.domain.ErrorType;
import com.sirh.modules.identity.application.dto.RbacDtos.RolePermissionsResponse;
import com.sirh.modules.identity.application.dto.RbacDtos.UpdateRolePermissionsRequest;
import com.sirh.modules.identity.application.ports.PermissionRepository;
import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RolePermissionServiceTest {

    private RoleRepository roleRepository;
    private PermissionRepository permissionRepository;
    private RolePermissionService service;

    @BeforeEach
    void setUp() {
        roleRepository = mock(RoleRepository.class);
        permissionRepository = mock(PermissionRepository.class);
        service = new RolePermissionService(roleRepository, permissionRepository);
    }

    @Test
    void shouldForbidAdminFromModifyingSuperAdminPermissions() {
        Role superAdminRole = Role.create(RoleCode.SUPER_ADMIN, Set.of("roles:read"));
        when(roleRepository.findById(superAdminRole.getId())).thenReturn(Optional.of(superAdminRole));

        CurrentUser adminActor = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "admin.rh@nova-conseil.fr",
                Set.of("ADMIN", "HR"),
                Set.of("roles:manage-permissions"));

        assertThatThrownBy(() -> service.updateRolePermissions(
                        superAdminRole.getId(), new UpdateRolePermissionsRequest(Set.of("roles:read")), adminActor))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);
    }

    @Test
    void shouldAllowAdminToUpdateManagerPermissions() {
        Role managerRole = Role.create(RoleCode.MANAGER, Set.of("employees:read:self"));
        when(roleRepository.findById(managerRole.getId())).thenReturn(Optional.of(managerRole));
        when(permissionRepository.findExistingCodes(Set.of("employees:read:self", "employees:read:team")))
                .thenReturn(Set.of("employees:read:self", "employees:read:team"));
        when(roleRepository.save(any(Role.class))).thenAnswer(inv -> inv.getArgument(0));

        CurrentUser adminActor = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "admin.rh@nova-conseil.fr",
                Set.of("ADMIN"),
                Set.of("roles:manage-permissions"));

        RolePermissionsResponse updated = service.updateRolePermissions(
                managerRole.getId(),
                new UpdateRolePermissionsRequest(Set.of("employees:read:self", "employees:read:team")),
                adminActor);

        assertThat(updated.permissions()).containsExactly("employees:read:self", "employees:read:team");
    }
}
