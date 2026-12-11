package com.sirh.modules.internallife.infrastructure.config;

import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.NotificationPublisher;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.internallife.application.ports.CommonDocumentRepository;
import com.sirh.modules.internallife.application.ports.OnboardingQuizAttemptRepository;
import com.sirh.modules.internallife.application.ports.OnboardingQuizRepository;
import com.sirh.modules.internallife.application.ports.RseIdeaRepository;
import com.sirh.modules.internallife.application.ports.StaffRepresentativeRepository;
import com.sirh.modules.internallife.application.service.CommonDocumentService;
import com.sirh.modules.internallife.application.service.InternalLifeReferenceChecker;
import com.sirh.modules.internallife.application.service.OnboardingQuizService;
import com.sirh.modules.internallife.application.service.RseIdeaService;
import com.sirh.modules.internallife.application.service.StaffRepresentativeService;
import com.sirh.modules.internallife.infrastructure.persistence.JpaCommonDocumentRepositoryAdapter;
import com.sirh.modules.internallife.infrastructure.persistence.JpaOnboardingQuizAttemptRepositoryAdapter;
import com.sirh.modules.internallife.infrastructure.persistence.JpaOnboardingQuizRepositoryAdapter;
import com.sirh.modules.internallife.infrastructure.persistence.JpaRseIdeaRepositoryAdapter;
import com.sirh.modules.internallife.infrastructure.persistence.JpaStaffRepresentativeRepositoryAdapter;
import com.sirh.modules.internallife.infrastructure.persistence.SpringDataCommonDocumentRepository;
import com.sirh.modules.internallife.infrastructure.persistence.SpringDataOnboardingQuizAttemptRepository;
import com.sirh.modules.internallife.infrastructure.persistence.SpringDataOnboardingQuizRepository;
import com.sirh.modules.internallife.infrastructure.persistence.SpringDataRseIdeaRepository;
import com.sirh.modules.internallife.infrastructure.persistence.SpringDataStaffRepresentativeRepository;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InternalLifeModuleConfiguration {

    @Bean
    public CommonDocumentRepository commonDocumentRepository(SpringDataCommonDocumentRepository springRepo) {
        return new JpaCommonDocumentRepositoryAdapter(springRepo);
    }

    @Bean
    public StaffRepresentativeRepository staffRepresentativeRepository(
            SpringDataStaffRepresentativeRepository springRepo) {
        return new JpaStaffRepresentativeRepositoryAdapter(springRepo);
    }

    @Bean
    public RseIdeaRepository rseIdeaRepository(SpringDataRseIdeaRepository springRepo) {
        return new JpaRseIdeaRepositoryAdapter(springRepo);
    }

    @Bean
    public OnboardingQuizRepository onboardingQuizRepository(SpringDataOnboardingQuizRepository springRepo) {
        return new JpaOnboardingQuizRepositoryAdapter(springRepo);
    }

    @Bean
    public OnboardingQuizAttemptRepository onboardingQuizAttemptRepository(
            SpringDataOnboardingQuizAttemptRepository springRepo) {
        return new JpaOnboardingQuizAttemptRepositoryAdapter(springRepo);
    }

    @Bean
    public CommonDocumentService commonDocumentService(
            CommonDocumentRepository documentRepository,
            OrganizationLookup organizationLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        return new CommonDocumentService(documentRepository, organizationLookup, fileStorageService, fileValidator);
    }

    @Bean
    public StaffRepresentativeService staffRepresentativeService(
            StaffRepresentativeRepository repository,
            OrganizationLookup organizationLookup,
            HumanResourcesLookup humanResourcesLookup) {
        return new StaffRepresentativeService(repository, organizationLookup, humanResourcesLookup);
    }

    @Bean
    public RseIdeaService rseIdeaService(
            RseIdeaRepository repository,
            OrganizationLookup organizationLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator,
            NotificationPublisher notificationPublisher,
            Clock clock) {
        return new RseIdeaService(
                repository, organizationLookup, fileStorageService, fileValidator, notificationPublisher, clock);
    }

    @Bean
    public OnboardingQuizService onboardingQuizService(
            OnboardingQuizRepository quizRepository,
            OnboardingQuizAttemptRepository attemptRepository,
            OrganizationLookup organizationLookup,
            Clock clock) {
        return new OnboardingQuizService(quizRepository, attemptRepository, organizationLookup, clock);
    }

    @Bean
    public InternalLifeReferenceChecker internalLifeReferenceChecker(
            CommonDocumentRepository commonDocumentRepository, RseIdeaRepository rseIdeaRepository) {
        return new InternalLifeReferenceChecker(commonDocumentRepository, rseIdeaRepository);
    }
}
