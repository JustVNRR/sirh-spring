package com.sirh.modules.notifications.application.service;

import com.sirh.buildingblocks.application.EmailService;
import com.sirh.modules.notifications.application.dto.NotificationDtos.EmailRetryRunSummary;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.domain.Notification;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

public class NotificationEmailRetryService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationEmailRetryService.class);
    private static final int STALE_PENDING_MINUTES = 2;

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final Clock clock;
    private final int maxAttempts;
    private final int batchSize;
    private final TransactionOperations transactionOperations;

    public NotificationEmailRetryService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            Clock clock,
            int maxAttempts,
            int batchSize) {
        this(
                notificationRepository,
                emailService,
                clock,
                maxAttempts,
                batchSize,
                TransactionOperations.withoutTransaction());
    }

    public NotificationEmailRetryService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            Clock clock,
            int maxAttempts,
            int batchSize,
            TransactionOperations transactionOperations) {
        this.notificationRepository =
                Objects.requireNonNull(notificationRepository, "notificationRepository must not be null");
        this.emailService = Objects.requireNonNull(emailService, "emailService must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.maxAttempts = Math.max(1, maxAttempts);
        this.batchSize = Math.max(1, batchSize);
        this.transactionOperations =
                Objects.requireNonNull(transactionOperations, "transactionOperations must not be null");
    }

    public EmailRetryRunSummary runRetry() {
        Instant stalePendingBeforeUtc = clock.instant().minus(STALE_PENDING_MINUTES, ChronoUnit.MINUTES);
        List<Notification> candidates =
                notificationRepository.findEmailsForRetry(maxAttempts, batchSize, stalePendingBeforeUtc);

        if (candidates.isEmpty()) {
            return new EmailRetryRunSummary(0, 0, 0);
        }

        int succeeded = 0;
        int failed = 0;
        for (Notification notification : candidates) {
            if (NotificationEmailDispatcher.tryDispatch(notification, emailService, clock, LOGGER)) {
                succeeded++;
            } else {
                failed++;
            }
        }

        transactionOperations.executeWithoutResult(status -> notificationRepository.saveAll(candidates));

        LOGGER.info(
                "Notification email retry run completed: {} processed, {} succeeded, {} failed.",
                candidates.size(),
                succeeded,
                failed);
        return new EmailRetryRunSummary(candidates.size(), succeeded, failed);
    }
}
