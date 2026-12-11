package com.sirh.modules.notifications.infrastructure.scheduler;

import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.modules.notifications.application.service.NotificationEmailRetryService;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public class NotificationEmailRetryScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationEmailRetryScheduler.class);
    private static final String LOCK_RESOURCE_NAME = "sirh:notifications:email-retry";

    private final NotificationEmailRetryService retryService;
    private final DistributedJobLock distributedJobLock;
    private final boolean enabled;

    public NotificationEmailRetryScheduler(
            NotificationEmailRetryService retryService, DistributedJobLock distributedJobLock, boolean enabled) {
        this.retryService = retryService;
        this.distributedJobLock = distributedJobLock;
        this.enabled = enabled;
    }

    @Scheduled(
            fixedDelayString =
                    "#{T(java.lang.Math).max(5, ${sirh.notifications.email-retry.interval-seconds:60}) * 1000L}")
    public void executeEmailRetry() {
        if (!enabled) {
            return;
        }
        Optional<DistributedJobLock.LockHandle> lockOpt = distributedJobLock.tryAcquire(LOCK_RESOURCE_NAME);
        if (lockOpt.isEmpty()) {
            LOGGER.debug("Skipping notification email retry run: another instance holds the distributed lock.");
            return;
        }
        DistributedJobLock.LockHandle lockHandle = lockOpt.get();
        try {
            retryService.runRetry();
        } finally {
            lockHandle.close();
        }
    }
}
