package com.sirh.modules.internallife.application.service;

import com.sirh.buildingblocks.application.ports.ContractTypeReferenceChecker;
import com.sirh.buildingblocks.application.ports.LocationReferenceChecker;
import com.sirh.modules.internallife.application.ports.CommonDocumentRepository;
import com.sirh.modules.internallife.application.ports.RseIdeaRepository;
import java.util.UUID;

public class InternalLifeReferenceChecker implements ContractTypeReferenceChecker, LocationReferenceChecker {

    private final CommonDocumentRepository commonDocumentRepository;
    private final RseIdeaRepository rseIdeaRepository;

    public InternalLifeReferenceChecker(
            CommonDocumentRepository commonDocumentRepository, RseIdeaRepository rseIdeaRepository) {
        this.commonDocumentRepository = commonDocumentRepository;
        this.rseIdeaRepository = rseIdeaRepository;
    }

    @Override
    public boolean isContractTypeReferenced(UUID contractTypeId) {
        return commonDocumentRepository.existsByContractTypeId(contractTypeId);
    }

    @Override
    public boolean isLocationReferenced(UUID locationId) {
        return rseIdeaRepository.existsByLocationId(locationId);
    }
}
