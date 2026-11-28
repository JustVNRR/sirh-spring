package com.sirh.modules.health.application.ports;

import com.sirh.modules.health.domain.Notification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    Optional<Notification> findById(UUID id);

    List<Notification> findByEmployeeId(UUID employeeId);

    long countUnreadByEmployeeId(UUID employeeId);

    void markAllAsReadByEmployeeId(UUID employeeId, Instant readAtUtc);

    Notification save(Notification notification);

    void deleteById(UUID id);
}
