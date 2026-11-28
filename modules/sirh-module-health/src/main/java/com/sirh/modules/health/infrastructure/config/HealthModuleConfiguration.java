package com.sirh.modules.health.infrastructure.config;

import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.ports.ExpiringDocumentsPort;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.modules.health.application.ports.MedicalVisitRepository;
import com.sirh.modules.health.application.ports.NotificationRepository;
import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import com.sirh.modules.health.application.service.MedicalVisitService;
import com.sirh.modules.health.application.service.NotificationLookupUseCase;
import com.sirh.modules.health.application.service.NotificationService;
import com.sirh.modules.health.infrastructure.persistence.JpaMedicalVisitRepositoryAdapter;
import com.sirh.modules.health.infrastructure.persistence.JpaNotificationRepositoryAdapter;
import com.sirh.modules.health.infrastructure.persistence.SpringDataMedicalVisitRepository;
import com.sirh.modules.health.infrastructure.persistence.SpringDataNotificationRepository;
import com.sirh.modules.health.infrastructure.scheduler.DailyRegulatoryReminderScheduler;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HealthModuleConfiguration {

    @Bean
    public MedicalVisitRepository medicalVisitRepository(SpringDataMedicalVisitRepository springRepo) {
        return new JpaMedicalVisitRepositoryAdapter(springRepo);
    }

    @Bean
    public NotificationRepository notificationRepository(SpringDataNotificationRepository springRepo) {
        return new JpaNotificationRepositoryAdapter(springRepo);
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
    public NotificationService notificationService(NotificationRepository notificationRepository, Clock clock) {
        return new NotificationService(notificationRepository, clock);
    }

    @Bean
    public NotificationLookupUseCase notificationLookupUseCase(NotificationRepository notificationRepository) {
        return new NotificationLookupUseCase(notificationRepository);
    }

    @Bean
    public DailyRegulatoryReminderService dailyRegulatoryReminderService(
            MedicalVisitRepository medicalVisitRepository,
            NotificationService notificationService,
            ExpiringDocumentsPort expiringDocumentsPort,
            HumanResourcesLookup humanResourcesLookup,
            IdentityUserProvisioningService identityProvisioning,
            EmailService emailService,
            Clock clock) {
        return new DailyRegulatoryReminderService(
                medicalVisitRepository,
                notificationService,
                expiringDocumentsPort,
                humanResourcesLookup,
                identityProvisioning,
                emailService,
                clock);
    }

    @Bean
    public DailyRegulatoryReminderScheduler dailyRegulatoryReminderScheduler(
            DailyRegulatoryReminderService reminderService,
            @Value("${sirh.health.scheduler.enabled:true}") boolean enabled) {
        return new DailyRegulatoryReminderScheduler(reminderService, enabled);
    }
}
