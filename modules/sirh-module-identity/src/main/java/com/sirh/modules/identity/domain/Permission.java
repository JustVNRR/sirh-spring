package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.BaseEntity;
import java.util.UUID;

public final class Permission extends BaseEntity {

    private final String code;
    private final String module;
    private final String description;

    public Permission(UUID id, String code, String module, String description) {
        super(id);
        this.code = code;
        this.module = module;
        this.description = description;
    }

    public static Permission create(String code, String module, String description) {
        return new Permission(com.sirh.buildingblocks.domain.UuidV7Generator.nextId(), code, module, description);
    }

    public String getCode() {
        return code;
    }

    public String getModule() {
        return module;
    }

    public String getDescription() {
        return description;
    }
}
