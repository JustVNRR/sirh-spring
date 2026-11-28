package com.sirh.modules.humanresources.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public final class Position extends AuditableEntity {

    private final UUID employeeId;
    private UUID companyId;
    private UUID locationId;
    private UUID contractTypeId;
    private UUID managerId;
    private String jobTitle;
    private String department;
    private String slug;
    private LocalDate startAt;
    private LocalDate endAt;
    private BigDecimal annualGrossSalary;

    private Position(
            UUID id,
            UUID employeeId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            String slug,
            LocalDate startAt,
            LocalDate endAt,
            BigDecimal annualGrossSalary,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.locationId = Objects.requireNonNull(locationId, "locationId must not be null");
        this.contractTypeId = Objects.requireNonNull(contractTypeId, "contractTypeId must not be null");
        this.managerId = managerId;
        this.jobTitle = requireNonBlank(jobTitle, "jobTitle");
        this.department = requireNonBlank(department, "department");
        this.slug = requireNonBlank(slug, "slug");
        this.startAt = Objects.requireNonNull(startAt, "startAt must not be null");
        this.endAt = endAt;
        this.annualGrossSalary = annualGrossSalary;
    }

    public static Position create(
            UUID id,
            UUID employeeId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            String slug,
            LocalDate startAt,
            LocalDate endAt,
            BigDecimal annualGrossSalary) {
        UUID effectiveId = id == null ? UuidV7Generator.nextId() : id;
        return new Position(
                effectiveId,
                employeeId,
                companyId,
                locationId,
                contractTypeId,
                managerId,
                jobTitle,
                department,
                slug,
                startAt,
                endAt,
                annualGrossSalary,
                null,
                null,
                null,
                null,
                0L);
    }

    public static Position reconstitute(
            UUID id,
            UUID employeeId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            String slug,
            LocalDate startAt,
            LocalDate endAt,
            BigDecimal annualGrossSalary,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new Position(
                id,
                employeeId,
                companyId,
                locationId,
                contractTypeId,
                managerId,
                jobTitle,
                department,
                slug,
                startAt,
                endAt,
                annualGrossSalary,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void update(
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            LocalDate startAt,
            LocalDate endAt,
            BigDecimal annualGrossSalary) {
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.locationId = Objects.requireNonNull(locationId, "locationId must not be null");
        this.contractTypeId = Objects.requireNonNull(contractTypeId, "contractTypeId must not be null");
        this.managerId = managerId;
        this.jobTitle = requireNonBlank(jobTitle, "jobTitle");
        this.department = requireNonBlank(department, "department");
        this.startAt = Objects.requireNonNull(startAt, "startAt must not be null");
        this.endAt = endAt;
        this.annualGrossSalary = annualGrossSalary;
    }

    public boolean isActiveOn(LocalDate referenceDate) {
        LocalDate date = referenceDate == null ? LocalDate.now() : referenceDate;
        return !startAt.isAfter(date) && (endAt == null || !endAt.isBefore(date));
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getLocationId() {
        return locationId;
    }

    public UUID getContractTypeId() {
        return contractTypeId;
    }

    public UUID getManagerId() {
        return managerId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public String getSlug() {
        return slug;
    }

    public LocalDate getStartAt() {
        return startAt;
    }

    public LocalDate getEndAt() {
        return endAt;
    }

    public BigDecimal getAnnualGrossSalary() {
        return annualGrossSalary;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
