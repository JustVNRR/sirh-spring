package com.sirh.modules.organization.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class Location extends AuditableEntity {

    public static final Pattern HEX_COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    public static final String DEFAULT_COLOR_CODE = "#2563EB";

    private UUID companyId;
    private String name;
    private String slug;
    private String address;
    private String postalCode;
    private String city;
    private String country;
    private String colorCode;
    private boolean published;

    public Location(
            UUID id,
            UUID companyId,
            String name,
            String slug,
            String address,
            String postalCode,
            String city,
            String country,
            String colorCode,
            boolean published,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.companyId = companyId;
        this.name = name;
        this.slug = slug;
        this.address = address;
        this.postalCode = postalCode;
        this.city = city;
        this.country = (country == null || country.isBlank()) ? "France" : country.trim();
        this.colorCode = normalizeColor(colorCode);
        this.published = published;
    }

    public static Location create(
            UUID explicitId,
            UUID companyId,
            String name,
            String slug,
            String address,
            String postalCode,
            String city,
            String country,
            String colorCode,
            boolean published) {
        return new Location(
                explicitId == null ? UuidV7Generator.nextId() : explicitId,
                companyId,
                name.trim(),
                slug,
                address,
                postalCode,
                city,
                country,
                colorCode,
                published,
                null,
                null,
                null,
                null,
                0L);
    }

    public void update(
            UUID companyId,
            String name,
            String slug,
            String address,
            String postalCode,
            String city,
            String country,
            String colorCode,
            boolean published) {
        this.companyId = companyId;
        this.name = name.trim();
        this.slug = slug;
        this.address = address;
        this.postalCode = postalCode;
        this.city = city;
        this.country = (country == null || country.isBlank()) ? "France" : country.trim();
        this.colorCode = normalizeColor(colorCode);
        this.published = published;
    }

    private static String normalizeColor(String colorCode) {
        if (colorCode == null || colorCode.isBlank()) {
            return DEFAULT_COLOR_CODE;
        }
        return colorCode.trim().toUpperCase(Locale.ROOT);
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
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

    public String getColorCode() {
        return colorCode;
    }

    public boolean isPublished() {
        return published;
    }
}
