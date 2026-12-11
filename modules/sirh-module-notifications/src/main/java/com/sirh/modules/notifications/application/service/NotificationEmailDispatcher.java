package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.EmailMessage;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.modules.notifications.domain.Notification;
import java.time.Clock;
import org.slf4j.Logger;

final class NotificationEmailDispatcher {

    private NotificationEmailDispatcher() {}

    static boolean tryDispatch(Notification notification, EmailService emailService, Clock clock, Logger logger) {
        String recipientEmail = notification.getRecipientEmail();
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return false;
        }
        try {
            String htmlBody = "<p>" + escapeHtml(notification.getContent()) + "</p>";
            emailService.send(
                    new EmailMessage(recipientEmail, notification.getSubject(), htmlBody, notification.getContent()));
            notification.markEmailSent(clock.instant());
            return true;
        } catch (RuntimeException ex) {
            logger.warn("Failed to deliver email for notification {}: {}", notification.getId(), ex.getMessage());
            notification.markEmailFailed(ex.getMessage());
            return false;
        }
    }

    private static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
