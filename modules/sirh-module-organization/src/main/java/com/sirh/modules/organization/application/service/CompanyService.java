package com.sirh.modules.organization.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.domain.SiretValidator;
import com.sirh.buildingblocks.domain.SlugGenerator;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CompanyResponse;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateCompanyRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateCompanyRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateCompanyStatusRequest;
import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.domain.Company;
import com.sirh.modules.organization.domain.OrganizationErrors;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class CompanyService {

    private final CompanyRepository companyRepository;

    public CompanyService(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    @Transactional(readOnly = true)
    public PagedResult<CompanyResponse> list(Boolean active, String search, PagedRequest pagedRequest) {
        PagedResult<Company> page = companyRepository.findPaged(active, search, pagedRequest);
        return PagedResult.of(
                page.items().stream().map(CompanyService::toResponse).toList(),
                page.page(),
                page.pageSize(),
                page.totalCount());
    }

    @Transactional(readOnly = true)
    public CompanyResponse getById(UUID id) {
        Company company = companyRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.companyNotFound()));
        return toResponse(company);
    }

    @Transactional
    public CompanyResponse create(CreateCompanyRequest request) {
        String normalizedSiret = normalizeSiret(request.siret());
        if (!SiretValidator.isValid(normalizedSiret)) {
            throw new DomainException(OrganizationErrors.invalidSiret());
        }
        if (companyRepository.existsBySiret(normalizedSiret)) {
            throw new DomainException(OrganizationErrors.duplicateSiret());
        }

        String slug = generateUniqueSlug(request.name(), null);
        Company company = Company.create(
                null,
                request.name(),
                slug,
                normalizedSiret,
                request.collectiveAgreement(),
                request.address(),
                request.postalCode(),
                request.city(),
                request.country());
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public CompanyResponse update(UUID id, UpdateCompanyRequest request) {
        Company company = companyRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.companyNotFound()));

        if (!company.getRowVersion().equals(request.rowVersion().trim())) {
            throw new DomainException(OrganizationErrors.concurrencyConflict());
        }

        String normalizedSiret = normalizeSiret(request.siret());
        if (!SiretValidator.isValid(normalizedSiret)) {
            throw new DomainException(OrganizationErrors.invalidSiret());
        }
        if (companyRepository.existsBySiretAndIdNot(normalizedSiret, id)) {
            throw new DomainException(OrganizationErrors.duplicateSiret());
        }

        String nextSlug = company.getName().equalsIgnoreCase(request.name().trim())
                ? company.getSlug()
                : generateUniqueSlug(request.name(), id);

        company.update(
                request.name(),
                nextSlug,
                normalizedSiret,
                request.collectiveAgreement(),
                request.address(),
                request.postalCode(),
                request.city(),
                request.country());
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public CompanyResponse updateStatus(UUID id, UpdateCompanyStatusRequest request) {
        Company company = companyRepository
                .findById(id)
                .orElseThrow(() -> new DomainException(OrganizationErrors.companyNotFound()));
        company.setActive(Boolean.TRUE.equals(request.active()));
        return toResponse(companyRepository.save(company));
    }

    private String generateUniqueSlug(String name, UUID excludedId) {
        String base = SlugGenerator.toSlug(name);
        if (base.isEmpty()) {
            base = "company";
        }
        String candidate = base;
        int suffix = 2;
        while (excludedId == null
                ? companyRepository.existsBySlug(candidate)
                : companyRepository.existsBySlugAndIdNot(candidate, excludedId)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private static String normalizeSiret(String raw) {
        return raw == null ? "" : raw.replaceAll("\\s+", "");
    }

    private static CompanyResponse toResponse(Company c) {
        return new CompanyResponse(
                c.getId(),
                c.getName(),
                c.getSlug(),
                c.getSiret(),
                c.getCollectiveAgreement(),
                c.getAddress(),
                c.getPostalCode(),
                c.getCity(),
                c.getCountry(),
                c.isActive(),
                c.getCreatedAtUtc(),
                c.getUpdatedAtUtc(),
                c.getRowVersion());
    }
}
