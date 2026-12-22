package com.sirh.modules.notifications.infrastructure.persistence;

import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.infrastructure.persistence.entity.NotificationJpaEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataNotificationRepository extends JpaRepository<NotificationJpaEntity, UUID> {

    @Query(
            """
            SELECT n FROM NotificationJpaEntity n
            WHERE n.recipientEmployeeId = :recipientEmployeeId
              AND n.visibleInApp = true
              AND (:isRead IS NULL OR n.read = :isRead)
              AND (:category IS NULL OR n.category = :category)
            ORDER BY n.createdAtUtc DESC
            """)
    Page<NotificationJpaEntity> findPagedByRecipient(
            @Param("recipientEmployeeId") UUID recipientEmployeeId,
            @Param("isRead") Boolean isRead,
            @Param("category") NotificationCategory category,
            Pageable pageable);

    long countByRecipientEmployeeIdAndVisibleInAppTrueAndReadFalse(UUID recipientEmployeeId);

    @Modifying(clearAutomatically = true)
    @Query(
            """
            UPDATE NotificationJpaEntity n
            SET n.read = true, n.readAtUtc = :readAtUtc, n.updatedAtUtc = :readAtUtc
            WHERE n.recipientEmployeeId = :recipientEmployeeId AND n.visibleInApp = true AND n.read = false
            """)
    void markAllAsReadByRecipient(
            @Param("recipientEmployeeId") UUID recipientEmployeeId, @Param("readAtUtc") Instant readAtUtc);

    @Query(
            """
            SELECT n FROM NotificationJpaEntity n
            WHERE n.recipientEmail IS NOT NULL
              AND n.emailAttemptCount < :maxAttempts
              AND (n.emailStatus = com.sirh.modules.notifications.domain.NotificationEmailStatus.FAILED
                   OR (n.emailStatus = com.sirh.modules.notifications.domain.NotificationEmailStatus.PENDING
                       AND n.createdAtUtc <= :stalePendingBeforeUtc))
            ORDER BY n.createdAtUtc ASC
            """)
    List<NotificationJpaEntity> findEmailsForRetry(
            @Param("maxAttempts") int maxAttempts,
            @Param("stalePendingBeforeUtc") Instant stalePendingBeforeUtc,
            Pageable pageable);
}
