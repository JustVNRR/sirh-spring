package com.sirh.modules.notifications.infrastructure.config;

import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.NotificationLookup;
import com.sirh.buildingblocks.application.ports.NotificationPolicyLookup;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.modules.notifications.application.ports.NotificationPolicyRepository;
import com.sirh.modules.notifications.application.ports.NotificationRepository;
import com.sirh.modules.notifications.application.service.NotificationEmailRetryService;
import com.sirh.modules.notifications.application.service.NotificationLookupUseCase;
import com.sirh.modules.notifications.application.service.NotificationPolicyLookupUseCase;
import com.sirh.modules.notifications.application.service.NotificationPolicyService;
import com.sirh.modules.notifications.application.service.NotificationPublisherService;
import com.sirh.modules.notifications.application.service.NotificationService;
import com.sirh.modules.notifications.domain.NotificationCategory;
import com.sirh.modules.notifications.infrastructure.persistence.JpaNotificationPolicyRepositoryAdapter;
import com.sirh.modules.notifications.infrastructure.persistence.JpaNotificationRepositoryAdapter;
import com.sirh.modules.notifications.infrastructure.persistence.SpringDataNotificationPolicyRepository;
import com.sirh.modules.notifications.infrastructure.persistence.SpringDataNotificationRepository;
import com.sirh.modules.notifications.infrastructure.persistence.SpringDataReminderDispatchRepository;
import com.sirh.modules.notifications.infrastructure.scheduler.NotificationEmailRetryScheduler;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(NotificationEmailRetryProperties.class)
public class NotificationsModuleConfiguration implements WebMvcConfigurer {

    @Bean
    public NotificationRepository notificationRepository(SpringDataNotificationRepository springRepo) {
        return new JpaNotificationRepositoryAdapter(springRepo);
    }

    @Bean
    public NotificationPolicyRepository notificationPolicyRepository(
            SpringDataNotificationPolicyRepository policyRepo, SpringDataReminderDispatchRepository dispatchRepo) {
        return new JpaNotificationPolicyRepositoryAdapter(policyRepo, dispatchRepo);
    }

    @Bean
    public NotificationService notificationService(NotificationRepository notificationRepository, Clock clock) {
        return new NotificationService(notificationRepository, clock);
    }

    @Bean
    public NotificationPolicyService notificationPolicyService(
            NotificationPolicyRepository policyRepository, IdentityUserProvisioningService identityProvisioning) {
        return new NotificationPolicyService(policyRepository, identityProvisioning);
    }

    @Bean
    public NotificationPolicyLookup notificationPolicyLookupUseCase(NotificationPolicyRepository policyRepository) {
        return new NotificationPolicyLookupUseCase(policyRepository);
    }

    @Bean
    public NotificationLookup notificationLookupUseCase(NotificationRepository notificationRepository) {
        return new NotificationLookupUseCase(notificationRepository);
    }

    @Bean
    public NotificationPublisher notificationPublisherService(
            NotificationRepository notificationRepository,
            NotificationPolicyRepository policyRepository,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            EmailService emailService,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        return new NotificationPublisherService(
                notificationRepository,
                policyRepository,
                humanResourcesLookup,
                identityProvisioning,
                emailService,
                clock,
                new TransactionTemplate(transactionManager));
    }

    @Bean
    public NotificationEmailRetryService notificationEmailRetryService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            Clock clock,
            NotificationEmailRetryProperties properties,
            PlatformTransactionManager transactionManager) {
        return new NotificationEmailRetryService(
                notificationRepository,
                emailService,
                clock,
                properties.maxAttempts(),
                properties.batchSize(),
                new TransactionTemplate(transactionManager));
    }

    @Bean
    public NotificationEmailRetryScheduler notificationEmailRetryScheduler(
            NotificationEmailRetryService retryService,
            DistributedJobLock distributedJobLock,
            NotificationEmailRetryProperties properties) {
        return new NotificationEmailRetryScheduler(retryService, distributedJobLock, properties.enabled());
    }

    @Bean
    public NotificationsDataSeeder notificationsDataSeeder(
            NotificationPolicyRepository policyRepository,
            @Value("${sirh.notifications.seed-on-startup:true}") boolean seedOnStartup) {
        return new NotificationsDataSeeder(policyRepository, seedOnStartup);
    }

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, NotificationCategory.class, NotificationCategory::fromValue);
    }
}
