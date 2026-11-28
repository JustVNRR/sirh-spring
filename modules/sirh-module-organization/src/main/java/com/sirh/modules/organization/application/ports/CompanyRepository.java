package com.sirh.modules.organization.application.ports;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.domain.Company;
import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository {

    PagedResult<Company> findPaged(Boolean active, String search, PagedRequest pagedRequest);

    Optional<Company> findById(UUID id);

    boolean existsBySiret(String siret);

    boolean existsBySiretAndIdNot(String siret, UUID excludedId);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID excludedId);

    Company save(Company company);
}
