package com.sirh.modules.contracts.application.ports;

import com.sirh.modules.contracts.domain.JobSheet;
import java.util.Optional;
import java.util.UUID;

public interface JobSheetRepository {

    Optional<JobSheet> findById(UUID id);

    Optional<JobSheet> findByPositionId(UUID positionId);

    boolean existsByPositionId(UUID positionId);

    JobSheet save(JobSheet jobSheet);

    void deleteById(UUID id);
}
