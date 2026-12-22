package com.sirh.buildingblocks.application.ports;

import java.util.Collection;
import java.util.UUID;

public interface NotificationPublisher {

    NotificationPublishResult publish(PublishNotificationItem item);

    NotificationPublishResult publishBatch(Collection<PublishNotificationItem> items);

    NotificationPublishResult publishEvent(PublishEventNotificationRequest request);

    NotificationPublishResult publishEventBatch(Collection<PublishEventNotificationRequest> requests);

    record PublishNotificationItem(
            UUID recipientEmployeeId,
            String category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            String recipientEmail,
            boolean sendEmail,
            boolean visibleInApp) {
        public PublishNotificationItem(
                UUID recipientEmployeeId,
                String category,
                String referenceEntity,
                UUID referenceId,
                String subject,
                String content,
                String recipientEmail,
                boolean sendEmail) {
            this(
                    recipientEmployeeId,
                    category,
                    referenceEntity,
                    referenceId,
                    subject,
                    content,
                    recipientEmail,
                    sendEmail,
                    true);
        }
    }

    record PublishEventNotificationRequest(
            String eventType,
            UUID subjectEmployeeId,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content) {}

    record NotificationPublishResult(int notificationsCreated, int emailsSent) {}
}
