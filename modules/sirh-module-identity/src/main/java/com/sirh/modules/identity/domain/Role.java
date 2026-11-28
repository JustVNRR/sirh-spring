package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.BaseEntity;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class Role extends BaseEntity {

    private final RoleCode code;
    private final String label;
    private final int priority;
    private final Set<String> permissionCodes;

    public Role(UUID id, RoleCode code, String label, int priority, Set<String> permissionCodes) {
        super(id);
        this.code = code;
        this.label = label;
        this.priority = priority;
        this.permissionCodes = new HashSet<>(permissionCodes == null ? Set.of() : permissionCodes);
    }

    public static Role create(RoleCode roleCode, Set<String> permissionCodes) {
        return new Role(
                com.sirh.buildingblocks.domain.UuidV7Generator.nextId(),
                roleCode,
                roleCode.getLabel(),
                roleCode.getPriority(),
                permissionCodes);
    }

    public RoleCode getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public int getPriority() {
        return priority;
    }

    public Set<String> getPermissionCodes() {
        return Collections.unmodifiableSet(permissionCodes);
    }

    public void replacePermissions(Set<String> newPermissionCodes) {
        this.permissionCodes.clear();
        if (newPermissionCodes != null) {
            this.permissionCodes.addAll(newPermissionCodes);
        }
    }
}
