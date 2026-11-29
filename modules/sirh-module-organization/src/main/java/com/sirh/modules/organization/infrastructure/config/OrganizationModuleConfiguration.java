package com.sirh.modules.organization.infrastructure.config;

import com.sirh.buildingblocks.application.ports.ContractTypeReferenceChecker;
import com.sirh.buildingblocks.application.ports.LocationReferenceChecker;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.application.ports.ContractTypeRepository;
import com.sirh.modules.organization.application.ports.LocationRepository;
import com.sirh.modules.organization.application.service.CompanyService;
import com.sirh.modules.organization.application.service.ContractTypeService;
import com.sirh.modules.organization.application.service.LocationService;
import com.sirh.modules.organization.application.service.OrganizationLookupUseCase;
import com.sirh.modules.organization.infrastructure.persistence.JpaCompanyRepositoryAdapter;
import com.sirh.modules.organization.infrastructure.persistence.JpaContractTypeRepositoryAdapter;
import com.sirh.modules.organization.infrastructure.persistence.JpaLocationRepositoryAdapter;
import com.sirh.modules.organization.infrastructure.persistence.SpringDataCompanyRepository;
import com.sirh.modules.organization.infrastructure.persistence.SpringDataContractTypeRepository;
import com.sirh.modules.organization.infrastructure.persistence.SpringDataLocationRepository;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(OrganizationSeedProperties.class)
public class OrganizationModuleConfiguration {

    @Bean
    public CompanyRepository companyRepository(SpringDataCompanyRepository jpaRepository) {
        return new JpaCompanyRepositoryAdapter(jpaRepository);
    }

    @Bean
    public LocationRepository locationRepository(SpringDataLocationRepository jpaRepository) {
        return new JpaLocationRepositoryAdapter(jpaRepository);
    }

    @Bean
    public ContractTypeRepository contractTypeRepository(SpringDataContractTypeRepository jpaRepository) {
        return new JpaContractTypeRepositoryAdapter(jpaRepository);
    }

    @Bean
    public CompanyService companyService(CompanyRepository companyRepository) {
        return new CompanyService(companyRepository);
    }

    @Bean
    public LocationService locationService(
            LocationRepository locationRepository,
            CompanyRepository companyRepository,
            List<LocationReferenceChecker> referenceCheckers) {
        return new LocationService(locationRepository, companyRepository, referenceCheckers);
    }

    @Bean
    public ContractTypeService contractTypeService(
            ContractTypeRepository contractTypeRepository, List<ContractTypeReferenceChecker> referenceCheckers) {
        return new ContractTypeService(contractTypeRepository, referenceCheckers);
    }

    @Bean
    public OrganizationLookup organizationLookup(
            CompanyRepository companyRepository,
            LocationRepository locationRepository,
            ContractTypeRepository contractTypeRepository) {
        return new OrganizationLookupUseCase(companyRepository, locationRepository, contractTypeRepository);
    }

    @Bean
    public OrganizationDataSeeder organizationDataSeeder(
            ContractTypeRepository contractTypeRepository,
            CompanyRepository companyRepository,
            LocationRepository locationRepository,
            OrganizationSeedProperties seedProperties) {
        return new OrganizationDataSeeder(
                contractTypeRepository, companyRepository, locationRepository, seedProperties);
    }
}
