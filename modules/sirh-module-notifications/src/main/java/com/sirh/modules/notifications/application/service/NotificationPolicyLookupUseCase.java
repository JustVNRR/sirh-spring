package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import org.springframework.transaction.annotation.Transactional;

public class NotificationPolicyLookupUseCase implements NotificationPolicyLookup {

    private final NotificationPolicyRepository policyRepository;

    public NotificationPolicyLookupUseCase(NotificationPolicyRepository policyRepository) {
        this.policyRepository = policyRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationPolicySnapshot> findPolicy(String eventType) {
        if (eventType == null || eventType.isBlank()) {
            return Optional.empty();
        }
        return policyRepository
                .findByEventType(eventType.trim())
                .map(p -> new NotificationPolicySnapshot(
                        p.getEventType(),
                        p.isEnabled(),
                        p.isInAppEnabled(),
                        p.isEmailEnabled(),
                        p.getLeadDays(),
                        p.isNotifySubjectEmployee(),
                        p.getTargetRoleCodes()));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<ReminderDispatchKey> findExistingDispatches(Collection<ReminderDispatchKey> keys) {
        if (keys == null || keys.isEmpty()) {
            return Set.of();
        }
        return policyRepository.findExistingDispatches(keys);
    }

    @Override
    @Transactional
    public void recordDispatches(Collection<ReminderDispatchKey> keys, Instant dispatchedAtUtc) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        policyRepository.recordDispatches(keys, dispatchedAtUtc);
    }
}
