package com.sirh.buildingblocks.application.ports;

import java.util.UUID;

public interface LocationReferenceChecker {

    boolean isLocationReferenced(UUID locationId);
}
