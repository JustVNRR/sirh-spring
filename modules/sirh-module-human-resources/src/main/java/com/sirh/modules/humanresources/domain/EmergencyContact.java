package com.sirh.modules.humanresources.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class EmergencyContact extends AuditableEntity {

    public static final int MAX_CONTACTS_PER_EMPLOYEE = 2;

    private final UUID employeeId;
    private String firstName;
    private String lastName;
    private String relationship;
    private String phoneNumber;
    private String secondaryPhone;
    private String email;

    private EmergencyContact(
            UUID id,
            UUID employeeId,
            String firstName,
            String lastName,
            String relationship,
            String phoneNumber,
            String secondaryPhone,
            String email,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.firstName = requireNonBlank(firstName, "firstName");
        this.lastName = requireNonBlank(lastName, "lastName");
        this.relationship = requireNonBlank(relationship, "relationship");
        this.phoneNumber = requireNonBlank(phoneNumber, "phoneNumber");
        this.secondaryPhone = normalizeNullable(secondaryPhone);
        this.email = normalizeNullable(email);
    }

    public static EmergencyContact create(
            UUID employeeId,
            String firstName,
            String lastName,
            String relationship,
            String phoneNumber,
            String secondaryPhone,
            String email) {
        return new EmergencyContact(
                UuidV7Generator.nextId(),
                employeeId,
                firstName,
                lastName,
                relationship,
                phoneNumber,
                secondaryPhone,
                email,
                null,
                null,
                null,
                null,
                0L);
    }

    public static EmergencyContact reconstitute(
            UUID id,
            UUID employeeId,
            String firstName,
            String lastName,
            String relationship,
            String phoneNumber,
            String secondaryPhone,
            String email,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new EmergencyContact(
                id,
                employeeId,
                firstName,
                lastName,
                relationship,
                phoneNumber,
                secondaryPhone,
                email,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void update(
            String firstName,
            String lastName,
            String relationship,
            String phoneNumber,
            String secondaryPhone,
            String email) {
        this.firstName = requireNonBlank(firstName, "firstName");
        this.lastName = requireNonBlank(lastName, "lastName");
        this.relationship = requireNonBlank(relationship, "relationship");
        this.phoneNumber = requireNonBlank(phoneNumber, "phoneNumber");
        this.secondaryPhone = normalizeNullable(secondaryPhone);
        this.email = normalizeNullable(email);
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

    public String getRelationship() {
        return relationship;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getSecondaryPhone() {
        return secondaryPhone;
    }

    public String getEmail() {
        return email;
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
