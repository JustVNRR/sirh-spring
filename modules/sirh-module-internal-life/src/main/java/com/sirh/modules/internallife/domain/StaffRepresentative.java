package com.sirh.modules.internallife.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class StaffRepresentative extends AuditableEntity {

    private UUID companyId;
    private UUID employeeId;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private StaffRepresentativeRole role;
    private boolean harassmentAdvisor;
    private LocalDate mandateStartDate;
    private LocalDate mandateEndDate;
    private String notes;

    private StaffRepresentative(
            UUID id,
            UUID companyId,
            UUID employeeId,
            String firstName,
            String lastName,
            String email,
            String phone,
            StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            String notes,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.employeeId = employeeId;
        this.firstName = requireNonBlank(firstName, "firstName");
        this.lastName = requireNonBlank(lastName, "lastName");
        this.email = normalizeEmail(email);
        this.phone = normalizeNullable(phone);
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.harassmentAdvisor = harassmentAdvisor;
        this.mandateStartDate = mandateStartDate;
        this.mandateEndDate = mandateEndDate;
        this.notes = normalizeNullable(notes);
    }

    public static StaffRepresentative create(
            UUID companyId,
            UUID employeeId,
            String firstName,
            String lastName,
            String email,
            String phone,
            StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            String notes) {
        return new StaffRepresentative(
                UuidV7Generator.nextId(),
                companyId,
                employeeId,
                firstName,
                lastName,
                email,
                phone,
                role,
                harassmentAdvisor,
                mandateStartDate,
                mandateEndDate,
                notes,
                null,
                null,
                null,
                null,
                0L);
    }

    public static StaffRepresentative reconstitute(
            UUID id,
            UUID companyId,
            UUID employeeId,
            String firstName,
            String lastName,
            String email,
            String phone,
            StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            String notes,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new StaffRepresentative(
                id,
                companyId,
                employeeId,
                firstName,
                lastName,
                email,
                phone,
                role,
                harassmentAdvisor,
                mandateStartDate,
                mandateEndDate,
                notes,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void update(
            UUID companyId,
            UUID employeeId,
            String firstName,
            String lastName,
            String email,
            String phone,
            StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            String notes) {
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.employeeId = employeeId;
        this.firstName = requireNonBlank(firstName, "firstName");
        this.lastName = requireNonBlank(lastName, "lastName");
        this.email = normalizeEmail(email);
        this.phone = normalizeNullable(phone);
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.harassmentAdvisor = harassmentAdvisor;
        this.mandateStartDate = mandateStartDate;
        this.mandateEndDate = mandateEndDate;
        this.notes = normalizeNullable(notes);
    }

    public static String normalizeEmail(String email) {
        return requireNonBlank(email, "email").toLowerCase(Locale.ROOT);
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public StaffRepresentativeRole getRole() {
        return role;
    }

    public boolean isHarassmentAdvisor() {
        return harassmentAdvisor;
    }

    public LocalDate getMandateStartDate() {
        return mandateStartDate;
    }

    public LocalDate getMandateEndDate() {
        return mandateEndDate;
    }

    public String getNotes() {
        return notes;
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
