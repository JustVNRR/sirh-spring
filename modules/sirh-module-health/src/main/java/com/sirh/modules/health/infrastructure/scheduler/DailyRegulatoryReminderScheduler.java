package com.sirh.modules.health.infrastructure.scheduler;

import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public class DailyRegulatoryReminderScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(DailyRegulatoryReminderScheduler.class);

    private final DailyRegulatoryReminderService reminderService;
    private final boolean enabled;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public DailyRegulatoryReminderScheduler(DailyRegulatoryReminderService reminderService, boolean enabled) {
        this.reminderService = reminderService;
        this.enabled = enabled;
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "Europe/Paris")
    public void executeDailyAtFourAmParis() {
        if (!enabled) {
            return;
        }
        if (!running.compareAndSet(false, true)) {
            LOGGER.warn("Skipping daily regulatory reminder run because a previous execution is still active");
            return;
        }
        try {
            reminderService.runDailyChecks();
        } finally {
            running.set(false);
        }
    }
}
