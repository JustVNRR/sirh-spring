package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeSummary;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService.UserRecipient;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationEmailStatus;
import com.sirh.modules.notifications.domain.NotificationErrors;
import com.sirh.modules.notifications.domain.NotificationPolicy;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

public class NotificationPublisherService implements NotificationPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationPublisherService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationPolicyRepository policyRepository;
    private final HumanResourcesLookup humanResourcesLookup;
    private final IdentityUserProvisioningService identityProvisioning;
    private final EmailService emailService;
    private final Clock clock;
    private final TransactionOperations transactionOperations;

    public NotificationPublisherService(
            NotificationRepository notificationRepository, EmailService emailService, Clock clock) {
        this(notificationRepository, null, null, null, emailService, clock, TransactionOperations.withoutTransaction());
    }

    public NotificationPublisherService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            Clock clock,
            TransactionOperations transactionOperations) {
        this(notificationRepository, null, null, null, emailService, clock, transactionOperations);
    }

    public NotificationPublisherService(
            NotificationRepository notificationRepository,
            NotificationPolicyRepository policyRepository,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            EmailService emailService,
            Clock clock,
            TransactionOperations transactionOperations) {
        this.notificationRepository =
                Objects.requireNonNull(notificationRepository, "notificationRepository must not be null");
        this.policyRepository = policyRepository;
        this.humanResourcesLookup = humanResourcesLookup;
        this.identityProvisioning = identityProvisioning;
        this.emailService = Objects.requireNonNull(emailService, "emailService must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.transactionOperations =
                Objects.requireNonNull(transactionOperations, "transactionOperations must not be null");
    }

    @Override
    public NotificationPublishResult publish(PublishNotificationItem item) {
        Objects.requireNonNull(item, "item must not be null");
        return publishBatch(List.of(item));
    }

    @Override
    public NotificationPublishResult publishBatch(Collection<PublishNotificationItem> items) {
        Objects.requireNonNull(items, "items must not be null");
        if (items.isEmpty()) {
            return new NotificationPublishResult(0, 0);
        }

        List<Notification> toPersist = new ArrayList<>(items.size());
        for (PublishNotificationItem item : items) {
            NotificationCategory category;
            try {
                category = NotificationCategory.fromValue(item.category());
            } catch (IllegalArgumentException ex) {
                throw new DomainException(NotificationErrors.invalidCategory(item.category()));
            }
            boolean hasEmailTarget = item.sendEmail()
                    && item.recipientEmail() != null
                    && !item.recipientEmail().isBlank();
            if (!item.visibleInApp() && !hasEmailTarget) {
                continue;
            }
            toPersist.add(Notification.create(
                    item.recipientEmployeeId(),
                    category,
                    item.referenceEntity(),
                    item.referenceId(),
                    item.subject(),
                    item.content(),
                    item.recipientEmail(),
                    item.sendEmail(),
                    item.visibleInApp()));
        }

        if (toPersist.isEmpty()) {
            return new NotificationPublishResult(0, 0);
        }

        // Persist notifications before attempting SMTP delivery so in-app alerts are never lost
        // and failed emails remain eligible for background retry.
        List<Notification> persisted =
                transactionOperations.execute(status -> notificationRepository.saveAll(toPersist));
        if (persisted == null || persisted.isEmpty()) {
            return new NotificationPublishResult(0, 0);
        }

        List<Notification> emailAttempted = new ArrayList<>();
        int emailsSent = 0;
        for (Notification notification : persisted) {
            if (notification.getEmailStatus() == NotificationEmailStatus.PENDING) {
                emailAttempted.add(notification);
                if (NotificationEmailDispatcher.tryDispatch(notification, emailService, clock, LOGGER)) {
                    emailsSent++;
                }
            }
        }

        if (!emailAttempted.isEmpty()) {
            transactionOperations.executeWithoutResult(status -> notificationRepository.saveAll(emailAttempted));
        }

        return new NotificationPublishResult(persisted.size(), emailsSent);
    }

    @Override
    public NotificationPublishResult publishEvent(PublishEventNotificationRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return publishEventBatch(List.of(request));
    }

    @Override
    public NotificationPublishResult publishEventBatch(Collection<PublishEventNotificationRequest> requests) {
        Objects.requireNonNull(requests, "requests must not be null");
        if (requests.isEmpty() || policyRepository == null) {
            return new NotificationPublishResult(0, 0);
        }

        Map<String, NotificationPolicy> policiesByEventType = new HashMap<>();
        for (NotificationPolicy policy : policyRepository.findAll()) {
            policiesByEventType.put(policy.getEventType().toLowerCase(Locale.ROOT), policy);
        }

        List<ActiveEventRequest> activeRequests = new ArrayList<>(requests.size());
        Set<String> requiredRoleCodes = new HashSet<>();
        for (PublishEventNotificationRequest request : requests) {
            if (request == null
                    || request.eventType() == null
                    || request.eventType().isBlank()) {
                continue;
            }
            NotificationPolicy policy =
                    policiesByEventType.get(request.eventType().trim().toLowerCase(Locale.ROOT));
            if (policy == null || !policy.isEnabled() || (!policy.isInAppEnabled() && !policy.isEmailEnabled())) {
                continue;
            }
            activeRequests.add(new ActiveEventRequest(request, policy));
            requiredRoleCodes.addAll(policy.getTargetRoleCodes());
        }

        if (activeRequests.isEmpty()) {
            return new NotificationPublishResult(0, 0);
        }

        Map<String, List<RecipientContact>> roleRecipientsCache = resolveRoleRecipients(requiredRoleCodes);
        Map<UUID, Optional<EmployeeSummary>> subjectEmployeeCache = new HashMap<>();
        List<PublishNotificationItem> itemsToPublish = new ArrayList<>();

        for (ActiveEventRequest entry : activeRequests) {
            PublishEventNotificationRequest request = entry.request();
            NotificationPolicy policy = entry.policy();
            Map<UUID, RecipientContact> recipients = new LinkedHashMap<>();

            if (policy.isNotifySubjectEmployee() && request.subjectEmployeeId() != null) {
                Optional<EmployeeSummary> subjectOpt =
                        resolveEmployeeCached(request.subjectEmployeeId(), subjectEmployeeCache);
                subjectOpt
                        .filter(EmployeeSummary::active)
                        .ifPresent(emp -> recipients.putIfAbsent(
                                emp.id(), new RecipientContact(emp.id(), emp.professionalEmail())));
            }

            for (String roleCode : policy.getTargetRoleCodes()) {
                for (RecipientContact contact : roleRecipientsCache.getOrDefault(roleCode, List.of())) {
                    recipients.putIfAbsent(contact.employeeId(), contact);
                }
            }

            for (RecipientContact recipient : recipients.values()) {
                itemsToPublish.add(new PublishNotificationItem(
                        recipient.employeeId(),
                        policy.getCategory().getJsonValue(),
                        request.referenceEntity(),
                        request.referenceId(),
                        request.subject(),
                        request.content(),
                        recipient.email(),
                        policy.isEmailEnabled(),
                        policy.isInAppEnabled()));
            }
        }

        return publishBatch(itemsToPublish);
    }

    private Map<String, List<RecipientContact>> resolveRoleRecipients(Set<String> roleCodes) {
        Map<String, List<RecipientContact>> result = new HashMap<>();
        if (roleCodes.isEmpty() || identityProvisioning == null) {
            return result;
        }
        Map<UUID, Optional<EmployeeSummary>> employeeCache = new HashMap<>();
        for (String roleCode : roleCodes) {
            List<UserRecipient> users = identityProvisioning.findActiveRecipientsByRoleCodes(Set.of(roleCode));
            List<RecipientContact> contacts = new ArrayList<>();
            for (UserRecipient user : users) {
                if (user.employeeId() == null) {
                    continue;
                }
                Optional<EmployeeSummary> empOpt = resolveEmployeeCached(user.employeeId(), employeeCache);
                if (empOpt.isPresent() && !empOpt.get().active()) {
                    continue;
                }
                String email = empOpt.map(EmployeeSummary::professionalEmail)
                        .filter(e -> !e.isBlank())
                        .orElse(user.email());
                contacts.add(new RecipientContact(user.employeeId(), email));
            }
            result.put(roleCode, contacts);
        }
        return result;
    }

    private Optional<EmployeeSummary> resolveEmployeeCached(
            UUID employeeId, Map<UUID, Optional<EmployeeSummary>> cache) {
        if (humanResourcesLookup == null) {
            return Optional.empty();
        }
        return cache.computeIfAbsent(employeeId, humanResourcesLookup::findEmployeeById);
    }

    private record ActiveEventRequest(PublishEventNotificationRequest request, NotificationPolicy policy) {}

    private record RecipientContact(UUID employeeId, String email) {}
}
