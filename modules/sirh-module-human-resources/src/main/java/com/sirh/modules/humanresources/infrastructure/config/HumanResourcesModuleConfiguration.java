package com.sirh.modules.humanresources.infrastructure.config;

import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.application.ports.PositionReferenceChecker;
import com.sirh.modules.humanresources.application.ports.EmergencyContactRepository;
import com.sirh.modules.humanresources.application.ports.EmployeeDocumentRepository;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.application.service.EmergencyContactService;
import com.sirh.modules.humanresources.application.service.EmployeeDocumentService;
import com.sirh.modules.humanresources.application.service.EmployeeService;
import com.sirh.modules.humanresources.application.service.ExpiringDocumentsUseCase;
import com.sirh.modules.humanresources.application.service.HumanResourcesLookupUseCase;
import com.sirh.modules.humanresources.application.service.PositionService;
import com.sirh.modules.humanresources.infrastructure.persistence.JpaEmergencyContactRepositoryAdapter;
import com.sirh.modules.humanresources.infrastructure.persistence.JpaEmployeeDocumentRepositoryAdapter;
import com.sirh.modules.humanresources.infrastructure.persistence.JpaEmployeeRepositoryAdapter;
import com.sirh.modules.humanresources.infrastructure.persistence.JpaPositionRepositoryAdapter;
import com.sirh.modules.humanresources.infrastructure.persistence.SpringDataEmergencyContactRepository;
import com.sirh.modules.humanresources.infrastructure.persistence.SpringDataEmployeeDocumentRepository;
import com.sirh.modules.humanresources.infrastructure.persistence.SpringDataEmployeeRepository;
import com.sirh.modules.humanresources.infrastructure.persistence.SpringDataPositionRepository;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(HumanResourcesSeedProperties.class)
public class HumanResourcesModuleConfiguration {

    @Bean
    public EmployeeRepository employeeRepository(SpringDataEmployeeRepository jpaRepository) {
        return new JpaEmployeeRepositoryAdapter(jpaRepository);
    }

    @Bean
    public EmergencyContactRepository emergencyContactRepository(
            SpringDataEmergencyContactRepository jpaRepository) {
        return new JpaEmergencyContactRepositoryAdapter(jpaRepository);
    }

    @Bean
    public PositionRepository positionRepository(SpringDataPositionRepository jpaRepository) {
        return new JpaPositionRepositoryAdapter(jpaRepository);
    }

    @Bean
    public EmployeeDocumentRepository employeeDocumentRepository(
            SpringDataEmployeeDocumentRepository jpaRepository) {
        return new JpaEmployeeDocumentRepositoryAdapter(jpaRepository);
    }

    @Bean
    public EmployeeService employeeService(
            EmployeeRepository employeeRepository,
            PositionRepository positionRepository,
            OrganizationLookup organizationLookup,
            IdentityUserProvisioningService identityProvisioning) {
        return new EmployeeService(employeeRepository, positionRepository, organizationLookup, identityProvisioning);
    }

    @Bean
    public EmergencyContactService emergencyContactService(
            EmergencyContactRepository emergencyContactRepository, EmployeeRepository employeeRepository) {
        return new EmergencyContactService(emergencyContactRepository, employeeRepository);
    }

    @Bean
    public PositionService positionService(
            PositionRepository positionRepository,
            EmployeeRepository employeeRepository,
            OrganizationLookup organizationLookup,
            List<PositionReferenceChecker> referenceCheckers) {
        return new PositionService(positionRepository, employeeRepository, organizationLookup, referenceCheckers);
    }

    @Bean
    public EmployeeDocumentService employeeDocumentService(
            EmployeeDocumentRepository documentRepository,
            EmployeeRepository employeeRepository,
            PositionRepository positionRepository,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        return new EmployeeDocumentService(
                documentRepository, employeeRepository, positionRepository, fileStorageService, fileValidator);
    }

    @Bean
    public HumanResourcesLookupUseCase humanResourcesLookupUseCase(
            EmployeeRepository employeeRepository, PositionRepository positionRepository) {
        return new HumanResourcesLookupUseCase(employeeRepository, positionRepository);
    }

    @Bean
    public ExpiringDocumentsUseCase expiringDocumentsUseCase(EmployeeDocumentRepository documentRepository) {
        return new ExpiringDocumentsUseCase(documentRepository);
    }

    @Bean
    public HumanResourcesDataSeeder humanResourcesDataSeeder(
            EmployeeRepository employeeRepository,
            PositionRepository positionRepository,
            IdentityUserProvisioningService identityProvisioning,
            OrganizationLookup organizationLookup,
            HumanResourcesSeedProperties seedProperties) {
        return new HumanResourcesDataSeeder(
                employeeRepository, positionRepository, identityProvisioning, organizationLookup, seedProperties);
    }
}
