package com.sirh.buildingblocks.application.ports;

import java.util.Collection;
import java.util.UUID;

public interface NotificationPublisher {

    NotificationPublishResult publish(PublishNotificationItem item);

    NotificationPublishResult publishBatch(Collection<PublishNotificationItem> items);

    record PublishNotificationItem(
            UUID recipientEmployeeId,
            String category,
            String referenceEntity,
            UUID referenceId,
            String subject,
            String content,
            String recipientEmail,
            boolean sendEmail) {}

    record NotificationPublishResult(int notificationsCreated, int emailsSent) {}
}
