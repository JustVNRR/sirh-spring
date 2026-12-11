package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.domain.NotificationEmailStatus;
import com.sirh.modules.notifications.domain.NotificationErrors;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

public class NotificationPublisherService implements NotificationPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationPublisherService.class);

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final Clock clock;
    private final TransactionOperations transactionOperations;

    public NotificationPublisherService(
            NotificationRepository notificationRepository, EmailService emailService, Clock clock) {
        this(notificationRepository, emailService, clock, TransactionOperations.withoutTransaction());
    }

    public NotificationPublisherService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            Clock clock,
            TransactionOperations transactionOperations) {
        this.notificationRepository =
                Objects.requireNonNull(notificationRepository, "notificationRepository must not be null");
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
            toPersist.add(Notification.create(
                    item.recipientEmployeeId(),
                    category,
                    item.referenceEntity(),
                    item.referenceId(),
                    item.subject(),
                    item.content(),
                    item.recipientEmail(),
                    item.sendEmail()));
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
}
