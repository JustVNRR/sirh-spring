package com.sirh.modules.health.application.service;

import com.sirh.buildingblocks.application.ports.NotificationLookup;
import com.sirh.modules.health.application.ports.NotificationRepository;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class NotificationLookupUseCase implements NotificationLookup {

    private final NotificationRepository notificationRepository;

    public NotificationLookupUseCase(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnreadNotifications(UUID employeeId) {
        if (employeeId == null) {
            return 0L;
        }
        return notificationRepository.countUnreadByEmployeeId(employeeId);
    }
}
