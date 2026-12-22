package com.sirh.modules.notifications.infrastructure.persistence;

import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup.ReminderDispatchKey;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import com.sirh.modules.notifications.infrastructure.persistence.entity.NotificationPolicyJpaEntity;
import com.sirh.modules.notifications.infrastructure.persistence.entity.ReminderDispatchJpaEntity;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class JpaNotificationPolicyRepositoryAdapter implements NotificationPolicyRepository {

    private final SpringDataNotificationPolicyRepository policyRepo;
    private final SpringDataReminderDispatchRepository dispatchRepo;

    public JpaNotificationPolicyRepositoryAdapter(
            SpringDataNotificationPolicyRepository policyRepo, SpringDataReminderDispatchRepository dispatchRepo) {
        this.policyRepo = policyRepo;
        this.dispatchRepo = dispatchRepo;
    }

    @Override
    public List<NotificationPolicy> findAll() {
        return policyRepo.findAll().stream()
                .map(JpaNotificationPolicyRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<NotificationPolicy> findByEventType(String eventType) {
        return policyRepo.findByEventTypeIgnoreCase(eventType).map(JpaNotificationPolicyRepositoryAdapter::toDomain);
    }

    @Override
    public NotificationPolicy save(NotificationPolicy policy) {
        NotificationPolicyJpaEntity entity =
                policyRepo.findById(policy.getId()).orElseGet(NotificationPolicyJpaEntity::new);
        applyToEntity(policy, entity);
        return toDomain(policyRepo.saveAndFlush(entity));
    }

    @Override
    public void saveAll(Collection<NotificationPolicy> policies) {
        if (policies.isEmpty()) {
            return;
        }
        List<UUID> ids = policies.stream().map(NotificationPolicy::getId).toList();
        Map<UUID, NotificationPolicyJpaEntity> existingById = policyRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(NotificationPolicyJpaEntity::getId, Function.identity()));

        List<NotificationPolicyJpaEntity> entities = new ArrayList<>(policies.size());
        for (NotificationPolicy policy : policies) {
            NotificationPolicyJpaEntity entity =
                    existingById.getOrDefault(policy.getId(), new NotificationPolicyJpaEntity());
            applyToEntity(policy, entity);
            entities.add(entity);
        }
        policyRepo.saveAllAndFlush(entities);
    }

    @Override
    public Set<ReminderDispatchKey> findExistingDispatches(Collection<ReminderDispatchKey> keys) {
        if (keys == null || keys.isEmpty()) {
            return Set.of();
        }
        Set<ReminderDispatchKey> requested = new HashSet<>(keys);
        Set<String> eventTypes =
                requested.stream().map(ReminderDispatchKey::eventType).collect(Collectors.toSet());
        Set<UUID> referenceIds =
                requested.stream().map(ReminderDispatchKey::referenceId).collect(Collectors.toSet());

        List<ReminderDispatchJpaEntity> candidates =
                dispatchRepo.findByEventTypeInAndReferenceIdIn(eventTypes, referenceIds);
        Set<ReminderDispatchKey> matched = new HashSet<>();
        for (ReminderDispatchJpaEntity entity : candidates) {
            ReminderDispatchKey key = new ReminderDispatchKey(
                    entity.getEventType(),
                    entity.getReferenceEntity(),
                    entity.getReferenceId(),
                    entity.getThresholdDays(),
                    entity.getTargetDateUtc());
            if (requested.contains(key)) {
                matched.add(key);
            }
        }
        return matched;
    }

    @Override
    public void recordDispatches(Collection<ReminderDispatchKey> keys, Instant dispatchedAtUtc) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        Set<ReminderDispatchKey> existing = findExistingDispatches(keys);
        Instant normalizedDispatchedAt = dispatchedAtUtc.truncatedTo(ChronoUnit.MICROS);
        List<ReminderDispatchJpaEntity> toInsert = new ArrayList<>();
        for (ReminderDispatchKey key : new HashSet<>(keys)) {
            if (existing.contains(key)) {
                continue;
            }
            ReminderDispatchJpaEntity entity = new ReminderDispatchJpaEntity();
            entity.setId(UuidV7Generator.nextId());
            entity.setEventType(key.eventType());
            entity.setReferenceEntity(key.referenceEntity());
            entity.setReferenceId(key.referenceId());
            entity.setThresholdDays(key.thresholdDays());
            entity.setTargetDateUtc(key.targetDateUtc());
            entity.setDispatchedAtUtc(normalizedDispatchedAt);
            toInsert.add(entity);
        }
        if (!toInsert.isEmpty()) {
            dispatchRepo.saveAllAndFlush(toInsert);
        }
    }

    private static void applyToEntity(NotificationPolicy policy, NotificationPolicyJpaEntity entity) {
        entity.setId(policy.getId());
        entity.setEventType(policy.getEventType());
        entity.setCategory(policy.getCategory());
        entity.setDisplayName(policy.getDisplayName());
        entity.setEnabled(policy.isEnabled());
        entity.setInAppEnabled(policy.isInAppEnabled());
        entity.setEmailEnabled(policy.isEmailEnabled());
        entity.setLeadDaysCsv(policy.getLeadDaysCsv());
        entity.setNotifySubjectEmployee(policy.isNotifySubjectEmployee());
        entity.setTargetRoleCodesCsv(policy.getTargetRoleCodesCsv());
        entity.setSupportsLeadDays(policy.isSupportsLeadDays());
        entity.setSupportsTargetRoles(policy.isSupportsTargetRoles());
    }

    private static NotificationPolicy toDomain(NotificationPolicyJpaEntity e) {
        return NotificationPolicy.reconstitute(
                e.getId(),
                e.getEventType(),
                e.getCategory(),
                e.getDisplayName(),
                e.isEnabled(),
                e.isInAppEnabled(),
                e.isEmailEnabled(),
                e.getLeadDaysCsv(),
                e.isNotifySubjectEmployee(),
                e.getTargetRoleCodesCsv(),
                e.isSupportsLeadDays(),
                e.isSupportsTargetRoles(),
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
