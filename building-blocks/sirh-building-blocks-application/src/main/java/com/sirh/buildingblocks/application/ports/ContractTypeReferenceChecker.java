package com.sirh.buildingblocks.application.ports;

import java.util.UUID;

public interface ContractTypeReferenceChecker {

    boolean isContractTypeReferenced(UUID contractTypeId);
}
