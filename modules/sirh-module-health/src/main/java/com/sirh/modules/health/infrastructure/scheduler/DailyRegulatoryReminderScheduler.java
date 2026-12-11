package com.sirh.modules.health.infrastructure.scheduler;

import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.modules.health.application.service.DailyHealthRemindersScheduleCalculator;
import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import com.sirh.modules.health.infrastructure.config.HealthRemindersProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

public class DailyRegulatoryReminderScheduler implements SchedulingConfigurer {

    private static final Logger LOGGER = LoggerFactory.getLogger(DailyRegulatoryReminderScheduler.class);
    private static final String LOCK_RESOURCE_NAME = "sirh:health:daily-reminders";

    private final DailyRegulatoryReminderService reminderService;
    private final DistributedJobLock distributedJobLock;
    private final HealthRemindersProperties properties;
    private final Clock clock;

    public DailyRegulatoryReminderScheduler(
            DailyRegulatoryReminderService reminderService,
            DistributedJobLock distributedJobLock,
            HealthRemindersProperties properties,
            Clock clock) {
        this.reminderService = reminderService;
        this.distributedJobLock = distributedJobLock;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        if (!properties.enabled()) {
            LOGGER.info("Daily health reminders scheduler is disabled.");
            return;
        }
        ZoneId zoneId = properties.resolveZoneId();
        taskRegistrar.addTriggerTask(this::executeDailyReminders, triggerContext -> {
            Instant reference = clock.instant();
            return DailyHealthRemindersScheduleCalculator.computeNextRunUtc(
                    reference, zoneId, properties.runAtHourLocal(), properties.runAtMinuteLocal());
        });
    }

    public void executeDailyReminders() {
        if (!properties.enabled()) {
            return;
        }
        Optional<DistributedJobLock.LockHandle> lockOpt = distributedJobLock.tryAcquire(LOCK_RESOURCE_NAME);
        if (lockOpt.isEmpty()) {
            LOGGER.info("Skipping daily health reminders run: another instance holds the distributed lock.");
            return;
        }
        DistributedJobLock.LockHandle lockHandle = lockOpt.get();
        try {
            reminderService.runDailyChecks();
        } finally {
            lockHandle.close();
        }
    }
}
