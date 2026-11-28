package com.sirh.modules.contracts.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class ContractModel extends AuditableEntity {

    private UUID companyId;
    private UUID contractTypeId;
    private String name;
    private String slug;
    private String description;
    private String templateContent;
    private boolean active;

    private ContractModel(
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            String name,
            String slug,
            String description,
            String templateContent,
            boolean active,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.contractTypeId = Objects.requireNonNull(contractTypeId, "contractTypeId must not be null");
        this.name = requireNonBlank(name, "name");
        this.slug = requireNonBlank(slug, "slug");
        this.description = normalizeNullable(description);
        this.templateContent = requireNonBlank(templateContent, "templateContent");
        this.active = active;
    }

    public static ContractModel create(
            UUID companyId,
            UUID contractTypeId,
            String name,
            String slug,
            String description,
            String templateContent,
            boolean active) {
        return new ContractModel(
                UuidV7Generator.nextId(),
                companyId,
                contractTypeId,
                name,
                slug,
                description,
                templateContent,
                active,
                null,
                null,
                null,
                null,
                0L);
    }

    public static ContractModel reconstitute(
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            String name,
            String slug,
            String description,
            String templateContent,
            boolean active,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new ContractModel(
                id,
                companyId,
                contractTypeId,
                name,
                slug,
                description,
                templateContent,
                active,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void update(
            UUID companyId,
            UUID contractTypeId,
            String name,
            String description,
            String templateContent,
            boolean active) {
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.contractTypeId = Objects.requireNonNull(contractTypeId, "contractTypeId must not be null");
        this.name = requireNonBlank(name, "name");
        this.description = normalizeNullable(description);
        this.templateContent = requireNonBlank(templateContent, "templateContent");
        this.active = active;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getContractTypeId() {
        return contractTypeId;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public String getDescription() {
        return description;
    }

    public String getTemplateContent() {
        return templateContent;
    }

    public boolean isActive() {
        return active;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeNullable(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
