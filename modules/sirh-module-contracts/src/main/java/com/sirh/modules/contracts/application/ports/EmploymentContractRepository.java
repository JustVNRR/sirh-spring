package com.sirh.modules.contracts.application.ports;

import com.sirh.modules.contracts.domain.EmploymentContract;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmploymentContractRepository {

    Optional<EmploymentContract> findById(UUID id);

    Optional<EmploymentContract> findByPositionId(UUID positionId);

    List<EmploymentContract> findAll();

    boolean existsByPositionId(UUID positionId);

    EmploymentContract save(EmploymentContract contract);

    void deleteById(UUID id);
}
