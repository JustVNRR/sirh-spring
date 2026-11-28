package com.sirh.modules.organization.infrastructure.persistence;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.domain.Company;
import com.sirh.modules.organization.infrastructure.persistence.entity.CompanyJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

public class JpaCompanyRepositoryAdapter implements CompanyRepository {

    private final SpringDataCompanyRepository jpaRepository;

    public JpaCompanyRepositoryAdapter(SpringDataCompanyRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public PagedResult<Company> findPaged(Boolean active, String search, PagedRequest pagedRequest) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<CompanyJpaEntity> page = jpaRepository.search(
                active, normalizedSearch, PageRequest.of(pagedRequest.zeroBasedPage(), pagedRequest.pageSize()));
        return PagedResult.of(
                page.getContent().stream().map(this::toDomain).toList(),
                pagedRequest.page(),
                pagedRequest.pageSize(),
                page.getTotalElements());
    }

    @Override
    public Optional<Company> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public boolean existsBySiret(String siret) {
        return jpaRepository.existsBySiret(siret);
    }

    @Override
    public boolean existsBySiretAndIdNot(String siret, UUID excludedId) {
        return jpaRepository.existsBySiretAndIdNot(siret, excludedId);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return jpaRepository.existsBySlug(slug);
    }

    @Override
    public boolean existsBySlugAndIdNot(String slug, UUID excludedId) {
        return jpaRepository.existsBySlugAndIdNot(slug, excludedId);
    }

    @Override
    public Company save(Company company) {
        CompanyJpaEntity entity = jpaRepository.findById(company.getId()).orElseGet(CompanyJpaEntity::new);
        entity.setId(company.getId());
        entity.setName(company.getName());
        entity.setSlug(company.getSlug());
        entity.setSiret(company.getSiret());
        entity.setCollectiveAgreement(company.getCollectiveAgreement());
        entity.setAddress(company.getAddress());
        entity.setPostalCode(company.getPostalCode());
        entity.setCity(company.getCity());
        entity.setCountry(company.getCountry());
        entity.setActive(company.isActive());
        return toDomain(jpaRepository.saveAndFlush(entity));
    }

    private Company toDomain(CompanyJpaEntity e) {
        return new Company(
                e.getId(),
                e.getName(),
                e.getSlug(),
                e.getSiret(),
                e.getCollectiveAgreement(),
                e.getAddress(),
                e.getPostalCode(),
                e.getCity(),
                e.getCountry(),
                e.isActive(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
