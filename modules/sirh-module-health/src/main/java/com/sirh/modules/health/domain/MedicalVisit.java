package com.sirh.modules.health.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class MedicalVisit extends AuditableEntity {

    private final UUID employeeId;
    private MedicalVisitType visitType;
    private Instant scheduledAtUtc;
    private String location;
    private String doctorName;
    private boolean carriedOut;
    private Instant carriedOutAtUtc;
    private String notes;
    private StoredAttachment convocation;
    private StoredAttachment report;
    private Instant reminderSentAtUtc;

    public record StoredAttachment(
            String storageKey, String originalFileName, String contentType, long sizeBytes, String sha256Hash) {
        public StoredAttachment {
            storageKey = requireNonBlank(storageKey, "storageKey");
            originalFileName = requireNonBlank(originalFileName, "originalFileName");
            contentType = requireNonBlank(contentType, "contentType");
            sha256Hash = requireNonBlank(sha256Hash, "sha256Hash");
            if (sizeBytes < 0) {
                throw new IllegalArgumentException("sizeBytes must be >= 0");
            }
        }
    }

    private MedicalVisit(
            UUID id,
            UUID employeeId,
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes,
            StoredAttachment convocation,
            StoredAttachment report,
            Instant reminderSentAtUtc,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.visitType = Objects.requireNonNull(visitType, "visitType must not be null");
        this.scheduledAtUtc = Objects.requireNonNull(scheduledAtUtc, "scheduledAtUtc must not be null");
        this.location = normalizeNullable(location);
        this.doctorName = normalizeNullable(doctorName);
        this.carriedOut = carriedOut;
        this.carriedOutAtUtc = carriedOut ? carriedOutAtUtc : null;
        this.notes = normalizeNullable(notes);
        this.convocation = Objects.requireNonNull(convocation, "convocation must not be null");
        this.report = report;
        this.reminderSentAtUtc = reminderSentAtUtc;
    }

    public static MedicalVisit create(
            UUID employeeId,
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes,
            StoredAttachment convocation,
            StoredAttachment report) {
        return new MedicalVisit(
                UuidV7Generator.nextId(),
                employeeId,
                visitType,
                scheduledAtUtc,
                location,
                doctorName,
                carriedOut,
                carriedOutAtUtc,
                notes,
                convocation,
                report,
                null,
                null,
                null,
                null,
                null,
                0L);
    }

    public static MedicalVisit reconstitute(
            UUID id,
            UUID employeeId,
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes,
            StoredAttachment convocation,
            StoredAttachment report,
            Instant reminderSentAtUtc,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new MedicalVisit(
                id,
                employeeId,
                visitType,
                scheduledAtUtc,
                location,
                doctorName,
                carriedOut,
                carriedOutAtUtc,
                notes,
                convocation,
                report,
                reminderSentAtUtc,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void updateDetails(
            MedicalVisitType visitType,
            Instant scheduledAtUtc,
            String location,
            String doctorName,
            boolean carriedOut,
            Instant carriedOutAtUtc,
            String notes) {
        this.visitType = Objects.requireNonNull(visitType, "visitType must not be null");
        this.scheduledAtUtc = Objects.requireNonNull(scheduledAtUtc, "scheduledAtUtc must not be null");
        this.location = normalizeNullable(location);
        this.doctorName = normalizeNullable(doctorName);
        this.carriedOut = carriedOut;
        this.carriedOutAtUtc = carriedOut ? carriedOutAtUtc : null;
        this.notes = normalizeNullable(notes);
    }

    public void replaceConvocation(StoredAttachment convocation) {
        this.convocation = Objects.requireNonNull(convocation, "convocation must not be null");
    }

    public void attachOrReplaceReport(StoredAttachment report) {
        this.report = Objects.requireNonNull(report, "report must not be null");
    }

    public void markReminderSent(Instant sentAtUtc) {
        this.reminderSentAtUtc = Objects.requireNonNull(sentAtUtc, "sentAtUtc must not be null");
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public MedicalVisitType getVisitType() {
        return visitType;
    }

    public Instant getScheduledAtUtc() {
        return scheduledAtUtc;
    }

    public String getLocation() {
        return location;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public boolean isCarriedOut() {
        return carriedOut;
    }

    public Instant getCarriedOutAtUtc() {
        return carriedOutAtUtc;
    }

    public String getNotes() {
        return notes;
    }

    public StoredAttachment getConvocation() {
        return convocation;
    }

    public StoredAttachment getReport() {
        return report;
    }

    public Instant getReminderSentAtUtc() {
        return reminderSentAtUtc;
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
