package com.sirh.modules.organization.application.ports;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.domain.ContractType;
import java.util.Optional;
import java.util.UUID;

public interface ContractTypeRepository {

    PagedResult<ContractType> findPaged(String search, Boolean active, PagedRequest pagedRequest);

    Optional<ContractType> findById(UUID id);

    Optional<ContractType> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, UUID excludedId);

    ContractType save(ContractType contractType);

    void deleteById(UUID id);
}
