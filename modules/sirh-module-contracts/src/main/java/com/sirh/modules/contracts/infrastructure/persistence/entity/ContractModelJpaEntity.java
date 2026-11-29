package com.sirh.modules.contracts.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "contract_models", catalog = "sirh_contracts")
public class ContractModelJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "company_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID companyId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "contract_type_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID contractTypeId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "slug", nullable = false, unique = true, length = 160)
    private String slug;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "template_content", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String templateContent;

    @Column(name = "active", nullable = false)
    private boolean active;

    public ContractModelJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public void setCompanyId(UUID companyId) {
        this.companyId = companyId;
    }

    public UUID getContractTypeId() {
        return contractTypeId;
    }

    public void setContractTypeId(UUID contractTypeId) {
        this.contractTypeId = contractTypeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTemplateContent() {
        return templateContent;
    }

    public void setTemplateContent(String templateContent) {
        this.templateContent = templateContent;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
