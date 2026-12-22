package com.sirh.modules.notifications.infrastructure.persistence;

import com.sirh.modules.notifications.infrastructure.persistence.entity.NotificationPolicyJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataNotificationPolicyRepository extends JpaRepository<NotificationPolicyJpaEntity, UUID> {

    Optional<NotificationPolicyJpaEntity> findByEventTypeIgnoreCase(String eventType);
}
