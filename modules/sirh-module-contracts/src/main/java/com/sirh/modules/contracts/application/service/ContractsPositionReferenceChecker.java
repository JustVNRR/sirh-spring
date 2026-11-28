package com.sirh.modules.contracts.application.service;

import com.sirh.buildingblocks.application.ports.PositionReferenceChecker;
import com.sirh.modules.contracts.application.ports.EmploymentContractRepository;
import com.sirh.modules.contracts.application.ports.JobSheetRepository;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class ContractsPositionReferenceChecker implements PositionReferenceChecker {

    private final EmploymentContractRepository contractRepository;
    private final JobSheetRepository jobSheetRepository;

    public ContractsPositionReferenceChecker(
            EmploymentContractRepository contractRepository, JobSheetRepository jobSheetRepository) {
        this.contractRepository = contractRepository;
        this.jobSheetRepository = jobSheetRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isPositionReferenced(UUID positionId) {
        if (positionId == null) {
            return false;
        }
        return contractRepository.existsByPositionId(positionId) || jobSheetRepository.existsByPositionId(positionId);
    }
}
