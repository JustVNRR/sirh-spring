package com.sirh.buildingblocks.application.ports;

import java.util.UUID;

public interface PositionReferenceChecker {

    boolean isPositionReferenced(UUID positionId);
}
