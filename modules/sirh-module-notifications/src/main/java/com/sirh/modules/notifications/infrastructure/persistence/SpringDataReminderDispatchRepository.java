package com.sirh.modules.notifications.infrastructure.persistence;

import com.sirh.modules.notifications.infrastructure.persistence.entity.ReminderDispatchJpaEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataReminderDispatchRepository extends JpaRepository<ReminderDispatchJpaEntity, UUID> {

    List<ReminderDispatchJpaEntity> findByEventTypeInAndReferenceIdIn(
            Collection<String> eventTypes, Collection<UUID> referenceIds);
}
