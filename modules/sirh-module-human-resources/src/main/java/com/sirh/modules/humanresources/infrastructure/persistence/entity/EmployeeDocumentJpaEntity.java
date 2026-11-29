package com.sirh.modules.humanresources.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import com.sirh.modules.humanresources.domain.EmployeeDocumentCategory;
import com.sirh.modules.humanresources.domain.EmployeeDocumentType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "employee_documents", catalog = "sirh_hr")
public class EmployeeDocumentJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "employee_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private EmployeeDocumentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 50)
    private EmployeeDocumentType documentType;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "storage_key", nullable = false, length = 500)
    private String storageKey;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "sha256_hash", nullable = false, length = 64, columnDefinition = "CHAR(64)")
    private String sha256Hash;

    @OneToOne(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private RqthCertificateDetailsJpaEntity rqthDetails;

    @OneToOne(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private ResidentPermitDetailsJpaEntity residentPermitDetails;

    public EmployeeDocumentJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(UUID employeeId) {
        this.employeeId = employeeId;
    }

    public EmployeeDocumentCategory getCategory() {
        return category;
    }

    public void setCategory(EmployeeDocumentCategory category) {
        this.category = category;
    }

    public EmployeeDocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(EmployeeDocumentType documentType) {
        this.documentType = documentType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getSha256Hash() {
        return sha256Hash;
    }

    public void setSha256Hash(String sha256Hash) {
        this.sha256Hash = sha256Hash;
    }

    public RqthCertificateDetailsJpaEntity getRqthDetails() {
        return rqthDetails;
    }

    public void setRqthDetails(RqthCertificateDetailsJpaEntity rqthDetails) {
        this.rqthDetails = rqthDetails;
        if (rqthDetails != null) {
            rqthDetails.setDocument(this);
        }
    }

    public ResidentPermitDetailsJpaEntity getResidentPermitDetails() {
        return residentPermitDetails;
    }

    public void setResidentPermitDetails(ResidentPermitDetailsJpaEntity residentPermitDetails) {
        this.residentPermitDetails = residentPermitDetails;
        if (residentPermitDetails != null) {
            residentPermitDetails.setDocument(this);
        }
    }
}
