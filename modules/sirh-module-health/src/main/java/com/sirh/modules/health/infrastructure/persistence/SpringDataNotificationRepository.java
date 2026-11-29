package com.sirh.modules.health.infrastructure.persistence;

import com.sirh.modules.health.infrastructure.persistence.entity.NotificationJpaEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataNotificationRepository extends JpaRepository<NotificationJpaEntity, UUID> {

    List<NotificationJpaEntity> findByEmployeeId(UUID employeeId);

    long countByEmployeeIdAndReadFalse(UUID employeeId);

    @Modifying(clearAutomatically = true)
    @Query(
            """
            UPDATE NotificationJpaEntity n
            SET n.read = true, n.readAtUtc = :readAtUtc
            WHERE n.employeeId = :employeeId AND n.read = false
            """)
    void markAllAsReadByEmployeeId(@Param("employeeId") UUID employeeId, @Param("readAtUtc") Instant readAtUtc);
}
