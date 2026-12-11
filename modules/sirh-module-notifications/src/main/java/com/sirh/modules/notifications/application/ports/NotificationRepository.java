package com.sirh.modules.notifications.application.ports;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    Optional<Notification> findById(UUID id);

    PagedResult<Notification> findPagedByRecipient(
            UUID recipientEmployeeId, Boolean isRead, NotificationCategory category, PagedRequest pageRequest);

    long countUnreadByRecipient(UUID recipientEmployeeId);

    void markAllAsReadByRecipient(UUID recipientEmployeeId, Instant readAtUtc);

    List<Notification> findEmailsForRetry(int maxAttempts, int batchSize, Instant stalePendingBeforeUtc);

    Notification save(Notification notification);

    List<Notification> saveAll(Collection<Notification> notifications);

    void deleteById(UUID id);
}
