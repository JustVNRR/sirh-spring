package com.sirh.modules.organization.infrastructure.persistence;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.application.ports.LocationRepository;
import com.sirh.modules.organization.domain.Location;
import com.sirh.modules.organization.infrastructure.persistence.entity.LocationJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

public class JpaLocationRepositoryAdapter implements LocationRepository {

    private final SpringDataLocationRepository jpaRepository;

    public JpaLocationRepositoryAdapter(SpringDataLocationRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public PagedResult<Location> findPaged(
            Boolean published, UUID companyId, String search, PagedRequest pagedRequest) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<LocationJpaEntity> page = jpaRepository.search(
                published,
                companyId,
                normalizedSearch,
                PageRequest.of(pagedRequest.zeroBasedPage(), pagedRequest.pageSize()));
        return PagedResult.of(
                page.getContent().stream().map(this::toDomain).toList(),
                pagedRequest.page(),
                pagedRequest.pageSize(),
                page.getTotalElements());
    }

    @Override
    public Optional<Location> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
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
    public Location save(Location location) {
        LocationJpaEntity entity = jpaRepository.findById(location.getId()).orElseGet(LocationJpaEntity::new);
        entity.setId(location.getId());
        entity.setCompanyId(location.getCompanyId());
        entity.setName(location.getName());
        entity.setSlug(location.getSlug());
        entity.setAddress(location.getAddress());
        entity.setPostalCode(location.getPostalCode());
        entity.setCity(location.getCity());
        entity.setCountry(location.getCountry());
        entity.setColorCode(location.getColorCode());
        entity.setPublished(location.isPublished());
        return toDomain(jpaRepository.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    private Location toDomain(LocationJpaEntity e) {
        return new Location(
                e.getId(),
                e.getCompanyId(),
                e.getName(),
                e.getSlug(),
                e.getAddress(),
                e.getPostalCode(),
                e.getCity(),
                e.getCountry(),
                e.getColorCode(),
                e.isPublished(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
