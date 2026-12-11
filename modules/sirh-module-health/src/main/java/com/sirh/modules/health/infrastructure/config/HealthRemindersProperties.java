package com.sirh.modules.health.infrastructure.config;

import java.time.DateTimeException;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sirh.health.reminders")
public record HealthRemindersProperties(boolean enabled, String timeZoneId, int runAtHourLocal, int runAtMinuteLocal) {

    private static final Logger LOGGER = LoggerFactory.getLogger(HealthRemindersProperties.class);
    public static final ZoneId DEFAULT_ZONE_ID = ZoneId.of("Europe/Paris");

    public HealthRemindersProperties {
        if (timeZoneId == null || timeZoneId.isBlank()) {
            timeZoneId = DEFAULT_ZONE_ID.getId();
        }
        runAtHourLocal = Math.clamp(runAtHourLocal, 0, 23);
        runAtMinuteLocal = Math.clamp(runAtMinuteLocal, 0, 59);
    }

    public ZoneId resolveZoneId() {
        return resolveZoneId(timeZoneId);
    }

    public static ZoneId resolveZoneId(String rawTimeZoneId) {
        if (rawTimeZoneId == null || rawTimeZoneId.isBlank()) {
            return DEFAULT_ZONE_ID;
        }
        try {
            return ZoneId.of(rawTimeZoneId.trim());
        } catch (DateTimeException ex) {
            LOGGER.warn(
                    "Invalid sirh.health.reminders.time-zone-id '{}'; falling back to {}",
                    rawTimeZoneId,
                    DEFAULT_ZONE_ID.getId());
            return DEFAULT_ZONE_ID;
        }
    }
}
