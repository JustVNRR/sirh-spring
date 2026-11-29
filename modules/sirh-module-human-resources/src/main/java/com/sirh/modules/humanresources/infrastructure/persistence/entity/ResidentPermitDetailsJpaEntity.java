package com.sirh.modules.humanresources.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.crypto.EncryptedStringAttributeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "resident_permit_details", catalog = "sirh_hr")
public class ResidentPermitDetailsJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "employee_document_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID employeeDocumentId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "employee_document_id")
    private EmployeeDocumentJpaEntity document;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "permit_number", nullable = false, length = 512)
    private String permitNumber;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "expiry_reminder_30_sent_at")
    private Instant expiryReminder30SentAt;

    @Column(name = "expiry_reminder_7_sent_at")
    private Instant expiryReminder7SentAt;

    public ResidentPermitDetailsJpaEntity() {}

    public UUID getEmployeeDocumentId() {
        return employeeDocumentId;
    }

    public void setEmployeeDocumentId(UUID employeeDocumentId) {
        this.employeeDocumentId = employeeDocumentId;
    }

    public EmployeeDocumentJpaEntity getDocument() {
        return document;
    }

    public void setDocument(EmployeeDocumentJpaEntity document) {
        this.document = document;
    }

    public String getPermitNumber() {
        return permitNumber;
    }

    public void setPermitNumber(String permitNumber) {
        this.permitNumber = permitNumber;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public Instant getExpiryReminder30SentAt() {
        return expiryReminder30SentAt;
    }

    public void setExpiryReminder30SentAt(Instant expiryReminder30SentAt) {
        this.expiryReminder30SentAt = expiryReminder30SentAt;
    }

    public Instant getExpiryReminder7SentAt() {
        return expiryReminder7SentAt;
    }

    public void setExpiryReminder7SentAt(Instant expiryReminder7SentAt) {
        this.expiryReminder7SentAt = expiryReminder7SentAt;
    }
}
