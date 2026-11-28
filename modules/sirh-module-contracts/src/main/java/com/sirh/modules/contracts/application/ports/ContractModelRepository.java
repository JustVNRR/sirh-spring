package com.sirh.modules.contracts.application.ports;

import com.sirh.modules.contracts.domain.ContractModel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContractModelRepository {

    Optional<ContractModel> findById(UUID id);

    List<ContractModel> findAll();

    boolean existsBySlug(String slug);

    ContractModel save(ContractModel model);

    void deleteById(UUID id);
}
