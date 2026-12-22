package com.sirh.buildingblocks.application.ports;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface NotificationPolicyLookup {

    Optional<NotificationPolicySnapshot> findPolicy(String eventType);

    Set<ReminderDispatchKey> findExistingDispatches(Collection<ReminderDispatchKey> keys);

    void recordDispatches(Collection<ReminderDispatchKey> keys, Instant dispatchedAtUtc);

    record NotificationPolicySnapshot(
            String eventType,
            boolean enabled,
            boolean inAppEnabled,
            boolean emailEnabled,
            List<Integer> leadDays,
            boolean notifySubjectEmployee,
            List<String> targetRoleCodes) {
        public NotificationPolicySnapshot {
            leadDays = leadDays == null ? List.of() : List.copyOf(leadDays);
            targetRoleCodes = targetRoleCodes == null ? List.of() : List.copyOf(targetRoleCodes);
        }
    }

    record ReminderDispatchKey(
            String eventType, String referenceEntity, UUID referenceId, int thresholdDays, Instant targetDateUtc) {
        public ReminderDispatchKey {
            targetDateUtc = targetDateUtc == null ? null : targetDateUtc.truncatedTo(ChronoUnit.MICROS);
        }
    }
}
