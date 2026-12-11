package com.sirh.modules.health.infrastructure.config;

import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import com.sirh.modules.health.application.service.MedicalVisitService;
import com.sirh.modules.health.infrastructure.persistence.JpaMedicalVisitRepositoryAdapter;
import com.sirh.modules.health.infrastructure.persistence.SpringDataMedicalVisitRepository;
import com.sirh.modules.health.infrastructure.scheduler.DailyRegulatoryReminderScheduler;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@EnableConfigurationProperties(HealthRemindersProperties.class)
public class HealthModuleConfiguration {

    @Bean
    public MedicalVisitRepository medicalVisitRepository(SpringDataMedicalVisitRepository springRepo) {
        return new JpaMedicalVisitRepositoryAdapter(springRepo);
    }

    @Bean
    public MedicalVisitService medicalVisitService(
            MedicalVisitRepository visitRepository,
            HumanResourcesLookup humanResourcesLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        return new MedicalVisitService(visitRepository, humanResourcesLookup, fileStorageService, fileValidator);
    }

    @Bean
    public DailyRegulatoryReminderService dailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationPublisher notificationPublisher,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            Clock clock,
            HealthRemindersProperties remindersProperties,
            PlatformTransactionManager transactionManager) {
        return new DailyRegulatoryReminderService(
                medicalVisitRepository,
                notificationPublisher,
                expiringDocumentsPort,
                humanResourcesLookup,
                identityProvisioning,
                clock,
                remindersProperties.resolveZoneId(),
                new TransactionTemplate(transactionManager));
    }

    @Bean
    public DailyRegulatoryReminderScheduler dailyRegulatoryReminderScheduler(
            DailyRegulatoryReminderService reminderService,
            DistributedJobLock distributedJobLock,
            HealthRemindersProperties remindersProperties,
            Clock clock) {
        return new DailyRegulatoryReminderScheduler(reminderService, distributedJobLock, remindersProperties, clock);
    }
}
