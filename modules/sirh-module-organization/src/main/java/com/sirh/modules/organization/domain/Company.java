package com.sirh.modules.organization.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.UUID;

public final class Company extends AuditableEntity {

    public static final String DEFAULT_COLLECTIVE_AGREEMENT = "Syntec";

    private String name;
    private String slug;
    private String siret;
    private String collectiveAgreement;
    private String address;
    private String postalCode;
    private String city;
    private String country;
    private boolean active;

    public Company(
            UUID id,
            String name,
            String slug,
            String siret,
            String collectiveAgreement,
            String address,
            String postalCode,
            String city,
            String country,
            boolean active,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.name = name;
        this.slug = slug;
        this.siret = siret;
        this.collectiveAgreement =
                (collectiveAgreement == null || collectiveAgreement.isBlank())
                        ? DEFAULT_COLLECTIVE_AGREEMENT
                        : collectiveAgreement.trim();
        this.address = address;
        this.postalCode = postalCode;
        this.city = city;
        this.country = (country == null || country.isBlank()) ? "France" : country.trim();
        this.active = active;
    }

    public static Company create(
            UUID explicitId,
            String name,
            String slug,
            String normalizedSiret,
            String collectiveAgreement,
            String address,
            String postalCode,
            String city,
            String country) {
        return new Company(
                explicitId == null ? UuidV7Generator.nextId() : explicitId,
                name.trim(),
                slug,
                normalizedSiret,
                collectiveAgreement,
                address,
                postalCode,
                city,
                country,
                true,
                null,
                null,
                null,
                null,
                0L);
    }

    public void update(
            String name,
            String slug,
            String normalizedSiret,
            String collectiveAgreement,
            String address,
            String postalCode,
            String city,
            String country) {
        this.name = name.trim();
        this.slug = slug;
        this.siret = normalizedSiret;
        this.collectiveAgreement =
                (collectiveAgreement == null || collectiveAgreement.isBlank())
                        ? DEFAULT_COLLECTIVE_AGREEMENT
                        : collectiveAgreement.trim();
        this.address = address;
        this.postalCode = postalCode;
        this.city = city;
        this.country = (country == null || country.isBlank()) ? "France" : country.trim();
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public String getSiret() {
        return siret;
    }

    public String getCollectiveAgreement() {
        return collectiveAgreement;
    }

    public String getAddress() {
        return address;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getCity() {
        return city;
    }

    public String getCountry() {
        return country;
    }

    public boolean isActive() {
        return active;
    }
}
