package com.sirh.modules.notifications.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sirh.notifications.email-retry")
public record NotificationEmailRetryProperties(boolean enabled, int intervalSeconds, int maxAttempts, int batchSize) {

    public NotificationEmailRetryProperties {
        if (intervalSeconds <= 0) {
            intervalSeconds = 60;
        }
        if (maxAttempts <= 0) {
            maxAttempts = 5;
        }
        if (batchSize <= 0) {
            batchSize = 50;
        }
    }
}
