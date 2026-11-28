package com.sirh.modules.organization.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public final class ContractType extends AuditableEntity {

    private String code;
    private String label;
    private final boolean system;
    private boolean active;

    public ContractType(
            UUID id,
            String code,
            String label,
            boolean system,
            boolean active,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.code = normalizeCode(code);
        this.label = label.trim();
        this.system = system;
        this.active = active;
    }

    public static ContractType createSystem(String code, String label) {
        return new ContractType(
                UuidV7Generator.nextId(), code, label, true, true, null, null, null, null, 0L);
    }

    public static ContractType createCustom(String code, String label, boolean active) {
        return new ContractType(
                UuidV7Generator.nextId(), code, label, false, active, null, null, null, null, 0L);
    }

    public static String normalizeCode(String rawCode) {
        return rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
    }

    public void update(String nextCode, String label, boolean active) {
        this.code = normalizeCode(nextCode);
        this.label = label.trim();
        this.active = active;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public boolean isSystem() {
        return system;
    }

    public boolean isActive() {
        return active;
    }
}
