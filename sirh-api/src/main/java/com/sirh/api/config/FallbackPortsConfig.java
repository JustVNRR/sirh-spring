package com.sirh.api.config;

import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.NotificationLookup;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Fallback inter-module lookup beans active only if the owning module bean is not registered.
 */
@AutoConfiguration
public class FallbackPortsConfig {

    @Bean
    @ConditionalOnMissingBean(HumanResourcesLookup.class)
    public HumanResourcesLookup fallbackHumanResourcesLookup() {
        return new HumanResourcesLookup() {
            @Override
            public Optional<EmployeeSummary> findEmployeeById(UUID employeeId) {
                return Optional.empty();
            }

            @Override
            public Optional<EmployeeContractProfile> findEmployeeContractProfile(UUID employeeId) {
                return Optional.empty();
            }

            @Override
            public Optional<ActivePositionSummary> findActivePositionByEmployeeId(UUID employeeId) {
                return Optional.empty();
            }

            @Override
            public Optional<PositionDetailSummary> findPositionById(UUID positionId) {
                return Optional.empty();
            }

            @Override
            public boolean isDirectManagerOf(UUID managerEmployeeId, UUID subordinateEmployeeId) {
                return false;
            }

            @Override
            public List<UUID> findDirectSubordinateIds(UUID managerEmployeeId) {
                return List.of();
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean(NotificationLookup.class)
    public NotificationLookup fallbackNotificationLookup() {
        return employeeId -> 0L;
    }

    @Bean
    @ConditionalOnMissingBean(NotificationPublisher.class)
    public NotificationPublisher fallbackNotificationPublisher() {
        return new NotificationPublisher() {
            @Override
            public NotificationPublishResult publish(PublishNotificationItem item) {
                return new NotificationPublishResult(0, 0);
            }

            @Override
            public NotificationPublishResult publishBatch(Collection<PublishNotificationItem> items) {
                return new NotificationPublishResult(0, 0);
            }

            @Override
            public NotificationPublishResult publishEvent(PublishEventNotificationRequest request) {
                return new NotificationPublishResult(0, 0);
            }

            @Override
            public NotificationPublishResult publishEventBatch(Collection<PublishEventNotificationRequest> requests) {
                return new NotificationPublishResult(0, 0);
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean(NotificationPolicyLookup.class)
    public NotificationPolicyLookup fallbackNotificationPolicyLookup() {
        return new NotificationPolicyLookup() {
            @Override
            public Optional<NotificationPolicySnapshot> findPolicy(String eventType) {
                return Optional.empty();
            }

            @Override
            public Set<ReminderDispatchKey> findExistingDispatches(Collection<ReminderDispatchKey> keys) {
                return Set.of();
            }

            @Override
            public void recordDispatches(Collection<ReminderDispatchKey> keys, Instant dispatchedAtUtc) {}
        };
    }

    @Bean
    @ConditionalOnMissingBean(DistributedJobLock.class)
    public DistributedJobLock fallbackDistributedJobLock() {
        return resourceName -> Optional.of(() -> {});
    }

    @Bean
    @ConditionalOnMissingBean(ExpiringDocumentsPort.class)
    public ExpiringDocumentsPort fallbackExpiringDocumentsPort() {
        return new ExpiringDocumentsPort() {
            @Override
            public List<ExpiringDocumentItem> findExpiringDocuments(LocalDate minExpiryDate, LocalDate maxExpiryDate) {
                return List.of();
            }

            @Override
            public void markExpiryReminder30Sent(UUID documentId, Instant sentAtUtc) {}

            @Override
            public void markExpiryReminder7Sent(UUID documentId, Instant sentAtUtc) {}
        };
    }
}
