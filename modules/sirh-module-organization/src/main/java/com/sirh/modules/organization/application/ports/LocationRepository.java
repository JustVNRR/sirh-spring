package com.sirh.modules.organization.application.ports;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.domain.Location;
import java.util.Optional;
import java.util.UUID;

public interface LocationRepository {

    PagedResult<Location> findPaged(Boolean published, UUID companyId, String search, PagedRequest pagedRequest);

    Optional<Location> findById(UUID id);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID excludedId);

    Location save(Location location);

    void deleteById(UUID id);
}
