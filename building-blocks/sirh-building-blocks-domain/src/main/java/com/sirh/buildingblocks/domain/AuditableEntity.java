package com.sirh.buildingblocks.domain;

import java.time.Instant;
import java.util.UUID;

public abstract class AuditableEntity extends BaseEntity {

    private Instant createdAtUtc;
    private String createdBy;
    private Instant updatedAtUtc;
    private String updatedBy;
    private long version;

    protected AuditableEntity() {
        super();
    }

    protected AuditableEntity(UUID id) {
        super(id);
    }

    protected AuditableEntity(
            UUID id,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id);
        this.createdAtUtc = createdAtUtc;
        this.createdBy = createdBy;
        this.updatedAtUtc = updatedAtUtc;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public Instant getCreatedAtUtc() {
        return createdAtUtc;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getUpdatedAtUtc() {
        return updatedAtUtc;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public long getVersion() {
        return version;
    }

    public String getRowVersion() {
        return String.valueOf(version);
    }

    public void setAuditMetadata(
            Instant createdAtUtc, String createdBy, Instant updatedAtUtc, String updatedBy, long version) {
        this.createdAtUtc = createdAtUtc;
        this.createdBy = createdBy;
        this.updatedAtUtc = updatedAtUtc;
        this.updatedBy = updatedBy;
        this.version = version;
    }
}
