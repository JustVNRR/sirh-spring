package com.sirh.modules.organization.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.ports.LocationReferenceChecker;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateLocationRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.LocationResponse;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateLocationRequest;
import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.application.ports.LocationRepository;
import com.sirh.modules.organization.domain.Location;
import com.sirh.modules.organization.domain.OrganizationErrors;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class LocationService {

    private final LocationRepository locationRepository;
    private final CompanyRepository companyRepository;
    private final List<LocationReferenceChecker> referenceCheckers;

    public LocationService(
            LocationRepository locationRepository,
            CompanyRepository companyRepository,
            List<LocationReferenceChecker> referenceCheckers) {
        this.locationRepository = locationRepository;
        this.companyRepository = companyRepository;
        this.referenceCheckers = referenceCheckers == null ? List.of() : List.copyOf(referenceCheckers);
    }

    @Transactional(readOnly = true)
    public PagedResult<LocationResponse> list(
            Boolean published, UUID companyId, String search, PagedRequest pagedRequest) {
        PagedResult<Location> page = locationRepository.findPaged(published, companyId, search, pagedRequest);
        return PagedResult.of(
                page.items().stream().map(LocationService::toResponse).toList(),
                page.page(),
                page.pageSize(),
                page.totalCount());
    }

    @Transactional(readOnly = true)
    public LocationResponse getById(UUID id) {
        Location location = locationRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.locationNotFound()));
        return toResponse(location);
    }

    @Transactional
    public LocationResponse create(CreateLocationRequest request) {
        if (companyRepository.findById(request.companyId()).isEmpty()) {
            throw new DomainException(OrganizationErrors.companyNotFound());
        }
        validateColorCode(request.colorCode());

        String slug = generateUniqueSlug(request.name(), null);
        Location location = Location.create(
                null,
                request.companyId(),
                request.name(),
                slug,
                request.address(),
                request.postalCode(),
                request.city(),
                request.country(),
                request.colorCode(),
                request.published() == null || request.published());
        return toResponse(locationRepository.save(location));
    }

    @Transactional
    public LocationResponse update(UUID id, UpdateLocationRequest request) {
        Location location = locationRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.locationNotFound()));

        if (!location.getRowVersion().equals(request.rowVersion().trim())) {
            throw new DomainException(OrganizationErrors.concurrencyConflict());
        }
        if (companyRepository.findById(request.companyId()).isEmpty()) {
            throw new DomainException(OrganizationErrors.companyNotFound());
        }
        validateColorCode(request.colorCode());

        String nextSlug = location.getName().equalsIgnoreCase(request.name().trim())
                ? location.getSlug()
                : generateUniqueSlug(request.name(), id);

        location.update(
                request.companyId(),
                request.name(),
                nextSlug,
                request.address(),
                request.postalCode(),
                request.city(),
                request.country(),
                request.colorCode(),
                Boolean.TRUE.equals(request.published()));
        return toResponse(locationRepository.save(location));
    }

    @Transactional
    public void delete(UUID id) {
        if (locationRepository.findById(id).isEmpty()) {
            throw new DomainException(OrganizationErrors.locationNotFound());
        }
        boolean referenced = referenceCheckers.stream().anyMatch(checker -> checker.isLocationReferenced(id));
        if (referenced) {
            throw new DomainException(OrganizationErrors.locationReferenced());
        }
        locationRepository.deleteById(id);
    }

    private static void validateColorCode(String colorCode) {
        if (colorCode != null
                && !colorCode.isBlank()
                && !Location.HEX_COLOR_PATTERN.matcher(colorCode.trim()).matches()) {
            throw new DomainException(OrganizationErrors.invalidColorCode());
        }
    }

    private String generateUniqueSlug(String name, UUID excludedId) {
        String base = SlugGenerator.toSlug(name);
        if (base.isEmpty()) {
            base = "location";
        }
        String candidate = base;
        int suffix = 2;
        while (excludedId == null
                ? locationRepository.existsBySlug(candidate)
                : locationRepository.existsBySlugAndIdNot(candidate, excludedId)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private static LocationResponse toResponse(Location l) {
        return new LocationResponse(
                l.getId(),
                l.getCompanyId(),
                l.getName(),
                l.getSlug(),
                l.getAddress(),
                l.getPostalCode(),
                l.getCity(),
                l.getCountry(),
                l.getColorCode(),
                l.isPublished(),
                l.getCreatedAtUtc(),
                l.getUpdatedAtUtc(),
                l.getRowVersion());
    }
}
