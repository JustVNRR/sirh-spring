package com.sirh.modules.health.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import com.sirh.modules.health.domain.MedicalVisitType;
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
@Table(name = "medical_visits", catalog = "sirh_health")
public class MedicalVisitJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "employee_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "visit_type", nullable = false, length = 40)
    private MedicalVisitType visitType;

    @Column(name = "scheduled_at_utc", nullable = false)
    private Instant scheduledAtUtc;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "doctor_name", length = 255)
    private String doctorName;

    @Column(name = "carried_out", nullable = false)
    private boolean carriedOut;

    @Column(name = "carried_out_at_utc")
    private Instant carriedOutAtUtc;

    @Column(name = "notes", length = 2000)
    private String notes;

    @Column(name = "convocation_storage_key", nullable = false, length = 512)
    private String convocationStorageKey;

    @Column(name = "convocation_file_name", nullable = false, length = 255)
    private String convocationFileName;

    @Column(name = "convocation_content_type", nullable = false, length = 128)
    private String convocationContentType;

    @Column(name = "convocation_size_bytes", nullable = false)
    private long convocationSizeBytes;

    @Column(name = "convocation_sha256_hash", nullable = false, length = 64)
    private String convocationSha256Hash;

    @Column(name = "report_storage_key", length = 512)
    private String reportStorageKey;

    @Column(name = "report_file_name", length = 255)
    private String reportFileName;

    @Column(name = "report_content_type", length = 128)
    private String reportContentType;

    @Column(name = "report_size_bytes")
    private Long reportSizeBytes;

    @Column(name = "report_sha256_hash", length = 64)
    private String reportSha256Hash;

    @Column(name = "reminder_sent_at_utc")
    private Instant reminderSentAtUtc;

    public MedicalVisitJpaEntity() {}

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

    public MedicalVisitType getVisitType() {
        return visitType;
    }

    public void setVisitType(MedicalVisitType visitType) {
        this.visitType = visitType;
    }

    public Instant getScheduledAtUtc() {
        return scheduledAtUtc;
    }

    public void setScheduledAtUtc(Instant scheduledAtUtc) {
        this.scheduledAtUtc = scheduledAtUtc;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public boolean isCarriedOut() {
        return carriedOut;
    }

    public void setCarriedOut(boolean carriedOut) {
        this.carriedOut = carriedOut;
    }

    public Instant getCarriedOutAtUtc() {
        return carriedOutAtUtc;
    }

    public void setCarriedOutAtUtc(Instant carriedOutAtUtc) {
        this.carriedOutAtUtc = carriedOutAtUtc;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getConvocationStorageKey() {
        return convocationStorageKey;
    }

    public void setConvocationStorageKey(String convocationStorageKey) {
        this.convocationStorageKey = convocationStorageKey;
    }

    public String getConvocationFileName() {
        return convocationFileName;
    }

    public void setConvocationFileName(String convocationFileName) {
        this.convocationFileName = convocationFileName;
    }

    public String getConvocationContentType() {
        return convocationContentType;
    }

    public void setConvocationContentType(String convocationContentType) {
        this.convocationContentType = convocationContentType;
    }

    public long getConvocationSizeBytes() {
        return convocationSizeBytes;
    }

    public void setConvocationSizeBytes(long convocationSizeBytes) {
        this.convocationSizeBytes = convocationSizeBytes;
    }

    public String getConvocationSha256Hash() {
        return convocationSha256Hash;
    }

    public void setConvocationSha256Hash(String convocationSha256Hash) {
        this.convocationSha256Hash = convocationSha256Hash;
    }

    public String getReportStorageKey() {
        return reportStorageKey;
    }

    public void setReportStorageKey(String reportStorageKey) {
        this.reportStorageKey = reportStorageKey;
    }

    public String getReportFileName() {
        return reportFileName;
    }

    public void setReportFileName(String reportFileName) {
        this.reportFileName = reportFileName;
    }

    public String getReportContentType() {
        return reportContentType;
    }

    public void setReportContentType(String reportContentType) {
        this.reportContentType = reportContentType;
    }

    public Long getReportSizeBytes() {
        return reportSizeBytes;
    }

    public void setReportSizeBytes(Long reportSizeBytes) {
        this.reportSizeBytes = reportSizeBytes;
    }

    public String getReportSha256Hash() {
        return reportSha256Hash;
    }

    public void setReportSha256Hash(String reportSha256Hash) {
        this.reportSha256Hash = reportSha256Hash;
    }

    public Instant getReminderSentAtUtc() {
        return reminderSentAtUtc;
    }

    public void setReminderSentAtUtc(Instant reminderSentAtUtc) {
        this.reminderSentAtUtc = reminderSentAtUtc;
    }
}
