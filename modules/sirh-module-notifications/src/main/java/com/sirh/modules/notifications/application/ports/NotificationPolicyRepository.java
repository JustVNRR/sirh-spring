package com.sirh.modules.notifications.application.ports;

import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup.ReminderDispatchKey;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface NotificationPolicyRepository {

    List<NotificationPolicy> findAll();

    Optional<NotificationPolicy> findByEventType(String eventType);

    NotificationPolicy save(NotificationPolicy policy);

    void saveAll(Collection<NotificationPolicy> policies);

    Set<ReminderDispatchKey> findExistingDispatches(Collection<ReminderDispatchKey> keys);

    void recordDispatches(Collection<ReminderDispatchKey> keys, Instant dispatchedAtUtc);
}
