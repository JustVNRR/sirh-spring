package com.sirh.modules.humanresources.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class Employee extends AuditableEntity {

    public static final int MAX_EMAIL_LOCAL_PART_LENGTH = 64;

    private UUID userId;
    private UUID companyId;
    private String firstName;
    private String lastName;
    private String slug;
    private String professionalEmail;
    private String personalEmail;
    private String personalPhone;
    private String address;
    private LocalDate birthDate;
    private String nationalId;
    private boolean active;

    private Employee(
            UUID id,
            UUID userId,
            UUID companyId,
            String firstName,
            String lastName,
            String slug,
            String professionalEmail,
            String personalEmail,
            String personalPhone,
            String address,
            LocalDate birthDate,
            String nationalId,
            boolean active,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.firstName = requireNonBlank(firstName, "firstName");
        this.lastName = requireNonBlank(lastName, "lastName");
        this.slug = requireNonBlank(slug, "slug");
        this.professionalEmail =
                requireNonBlank(professionalEmail, "professionalEmail").toLowerCase(Locale.ROOT);
        this.personalEmail = normalizeNullable(personalEmail);
        this.personalPhone = normalizeNullable(personalPhone);
        this.address = normalizeNullable(address);
        this.birthDate = birthDate;
        this.nationalId = normalizeNullable(nationalId);
        this.active = active;
    }

    public static Employee create(
            UUID id,
            UUID userId,
            UUID companyId,
            String firstName,
            String lastName,
            String slug,
            String professionalEmail,
            String personalEmail,
            String personalPhone,
            String address,
            LocalDate birthDate,
            String nationalId) {
        UUID effectiveId = id == null ? UuidV7Generator.nextId() : id;
        return new Employee(
                effectiveId,
                userId,
                companyId,
                firstName,
                lastName,
                slug,
                professionalEmail,
                personalEmail,
                personalPhone,
                address,
                birthDate,
                nationalId,
                true,
                null,
                null,
                null,
                null,
                0L);
    }

    public static Employee reconstitute(
            UUID id,
            UUID userId,
            UUID companyId,
            String firstName,
            String lastName,
            String slug,
            String professionalEmail,
            String personalEmail,
            String personalPhone,
            String address,
            LocalDate birthDate,
            String nationalId,
            boolean active,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new Employee(
                id,
                userId,
                companyId,
                firstName,
                lastName,
                slug,
                professionalEmail,
                personalEmail,
                personalPhone,
                address,
                birthDate,
                nationalId,
                active,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void updateProfile(
            UUID companyId,
            String firstName,
            String lastName,
            String personalEmail,
            String personalPhone,
            String address,
            LocalDate birthDate,
            String nationalId) {
        this.companyId = Objects.requireNonNull(companyId, "companyId must not be null");
        this.firstName = requireNonBlank(firstName, "firstName");
        this.lastName = requireNonBlank(lastName, "lastName");
        this.personalEmail = normalizeNullable(personalEmail);
        this.personalPhone = normalizeNullable(personalPhone);
        this.address = normalizeNullable(address);
        this.birthDate = birthDate;
        this.nationalId = normalizeNullable(nationalId);
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    /**
     * Generates a professional email following the rule:
     * {@code <firstInitial><normalizedLastName>[suffix]@<companySlug>.fr}
     * with local-part capped at 64 characters.
     */
    public static String buildProfessionalEmail(
            String firstName, String lastName, String companySlug, int collisionSuffix) {
        String normalizedFirst = SlugGenerator.toSlug(firstName).replace("-", "");
        String normalizedLast = SlugGenerator.toSlug(lastName).replace("-", "");
        String initial = normalizedFirst.isEmpty() ? "x" : normalizedFirst.substring(0, 1);
        String baseLocal = initial + (normalizedLast.isEmpty() ? "employee" : normalizedLast);
        String suffixStr = collisionSuffix <= 1 ? "" : String.valueOf(collisionSuffix);
        int maxBaseLen = MAX_EMAIL_LOCAL_PART_LENGTH - suffixStr.length();
        String truncatedBase = baseLocal.length() > maxBaseLen ? baseLocal.substring(0, maxBaseLen) : baseLocal;
        String domain = SlugGenerator.toSlug(companySlug);
        if (domain.isEmpty()) {
            domain = "company";
        }
        return (truncatedBase + suffixStr + "@" + domain + ".fr").toLowerCase(Locale.ROOT);
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getSlug() {
        return slug;
    }

    public String getProfessionalEmail() {
        return professionalEmail;
    }

    public String getPersonalEmail() {
        return personalEmail;
    }

    public String getPersonalPhone() {
        return personalPhone;
    }

    public String getAddress() {
        return address;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getNationalId() {
        return nationalId;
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
