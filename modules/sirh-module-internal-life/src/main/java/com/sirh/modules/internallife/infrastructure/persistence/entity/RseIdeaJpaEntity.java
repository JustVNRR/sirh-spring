package com.sirh.modules.internallife.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import com.sirh.modules.internallife.domain.RseIdeaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "rse_ideas", catalog = "sirh_internal_life")
public class RseIdeaJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "author_employee_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID authorEmployeeId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "location_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID locationId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RseIdeaStatus status;

    @Column(name = "hr_comment", length = 2000)
    private String hrComment;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "treated_by_user_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID treatedByUserId;

    @Column(name = "treated_at_utc")
    private Instant treatedAtUtc;

    @Column(name = "attachment_storage_key", length = 512)
    private String attachmentStorageKey;

    @Column(name = "attachment_file_name", length = 255)
    private String attachmentFileName;

    @Column(name = "attachment_content_type", length = 128)
    private String attachmentContentType;

    @Column(name = "attachment_size_bytes")
    private Long attachmentSizeBytes;

    @Column(name = "attachment_sha256_hash", length = 64)
    private String attachmentSha256Hash;

    public RseIdeaJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getAuthorEmployeeId() {
        return authorEmployeeId;
    }

    public void setAuthorEmployeeId(UUID authorEmployeeId) {
        this.authorEmployeeId = authorEmployeeId;
    }

    public UUID getLocationId() {
        return locationId;
    }

    public void setLocationId(UUID locationId) {
        this.locationId = locationId;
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

    public RseIdeaStatus getStatus() {
        return status;
    }

    public void setStatus(RseIdeaStatus status) {
        this.status = status;
    }

    public String getHrComment() {
        return hrComment;
    }

    public void setHrComment(String hrComment) {
        this.hrComment = hrComment;
    }

    public UUID getTreatedByUserId() {
        return treatedByUserId;
    }

    public void setTreatedByUserId(UUID treatedByUserId) {
        this.treatedByUserId = treatedByUserId;
    }

    public Instant getTreatedAtUtc() {
        return treatedAtUtc;
    }

    public void setTreatedAtUtc(Instant treatedAtUtc) {
        this.treatedAtUtc = treatedAtUtc;
    }

    public String getAttachmentStorageKey() {
        return attachmentStorageKey;
    }

    public void setAttachmentStorageKey(String attachmentStorageKey) {
        this.attachmentStorageKey = attachmentStorageKey;
    }

    public String getAttachmentFileName() {
        return attachmentFileName;
    }

    public void setAttachmentFileName(String attachmentFileName) {
        this.attachmentFileName = attachmentFileName;
    }

    public String getAttachmentContentType() {
        return attachmentContentType;
    }

    public void setAttachmentContentType(String attachmentContentType) {
        this.attachmentContentType = attachmentContentType;
    }

    public Long getAttachmentSizeBytes() {
        return attachmentSizeBytes;
    }

    public void setAttachmentSizeBytes(Long attachmentSizeBytes) {
        this.attachmentSizeBytes = attachmentSizeBytes;
    }

    public String getAttachmentSha256Hash() {
        return attachmentSha256Hash;
    }

    public void setAttachmentSha256Hash(String attachmentSha256Hash) {
        this.attachmentSha256Hash = attachmentSha256Hash;
    }
}
