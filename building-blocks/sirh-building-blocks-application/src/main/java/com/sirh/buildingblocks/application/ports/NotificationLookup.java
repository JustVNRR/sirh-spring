package com.sirh.buildingblocks.application.ports;

import java.util.UUID;

public interface NotificationLookup {

    long countUnreadNotifications(UUID employeeId);
}
