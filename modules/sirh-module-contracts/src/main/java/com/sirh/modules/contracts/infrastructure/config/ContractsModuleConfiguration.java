package com.sirh.modules.contracts.infrastructure.config;

import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.application.ports.PositionReferenceChecker;
import com.sirh.modules.contracts.application.ports.ContractModelRepository;
import com.sirh.modules.contracts.application.ports.EmploymentContractRepository;
import com.sirh.modules.contracts.application.ports.JobSheetRepository;
import com.sirh.modules.contracts.application.ports.PdfContractGenerator;
import com.sirh.modules.contracts.application.service.ContractModelService;
import com.sirh.modules.contracts.application.service.ContractsPositionReferenceChecker;
import com.sirh.modules.contracts.application.service.EmploymentContractService;
import com.sirh.modules.contracts.application.service.JobSheetService;
import com.sirh.modules.contracts.infrastructure.pdf.PebbleCommonMarkPdfContractGenerator;
import com.sirh.modules.contracts.infrastructure.persistence.JpaContractModelRepositoryAdapter;
import com.sirh.modules.contracts.infrastructure.persistence.JpaEmploymentContractRepositoryAdapter;
import com.sirh.modules.contracts.infrastructure.persistence.JpaJobSheetRepositoryAdapter;
import com.sirh.modules.contracts.infrastructure.persistence.SpringDataContractModelRepository;
import com.sirh.modules.contracts.infrastructure.persistence.SpringDataEmploymentContractRepository;
import com.sirh.modules.contracts.infrastructure.persistence.SpringDataJobSheetRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ContractsModuleConfiguration {

    @Bean
    public ContractModelRepository contractModelRepository(SpringDataContractModelRepository jpaRepository) {
        return new JpaContractModelRepositoryAdapter(jpaRepository);
    }

    @Bean
    public EmploymentContractRepository employmentContractRepository(
            SpringDataEmploymentContractRepository jpaRepository) {
        return new JpaEmploymentContractRepositoryAdapter(jpaRepository);
    }

    @Bean
    public JobSheetRepository jobSheetRepository(SpringDataJobSheetRepository jpaRepository) {
        return new JpaJobSheetRepositoryAdapter(jpaRepository);
    }

    @Bean
    public PdfContractGenerator pdfContractGenerator() {
        return new PebbleCommonMarkPdfContractGenerator();
    }

    @Bean
    public ContractModelService contractModelService(
            ContractModelRepository modelRepository,
            OrganizationLookup organizationLookup,
            HumanResourcesLookup humanResourcesLookup,
            PdfContractGenerator pdfContractGenerator) {
        return new ContractModelService(
                modelRepository, organizationLookup, humanResourcesLookup, pdfContractGenerator);
    }

    @Bean
    public EmploymentContractService employmentContractService(
            EmploymentContractRepository contractRepository,
            ContractModelRepository modelRepository,
            HumanResourcesLookup humanResourcesLookup,
            OrganizationLookup organizationLookup,
            PdfContractGenerator pdfContractGenerator,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        return new EmploymentContractService(
                contractRepository,
                modelRepository,
                humanResourcesLookup,
                organizationLookup,
                pdfContractGenerator,
                fileStorageService,
                fileValidator);
    }

    @Bean
    public JobSheetService jobSheetService(
            JobSheetRepository jobSheetRepository,
            HumanResourcesLookup humanResourcesLookup,
            FileStorageService fileStorageService,
            FileValidator fileValidator) {
        return new JobSheetService(jobSheetRepository, humanResourcesLookup, fileStorageService, fileValidator);
    }

    @Bean
    public PositionReferenceChecker contractsPositionReferenceChecker(
            EmploymentContractRepository contractRepository, JobSheetRepository jobSheetRepository) {
        return new ContractsPositionReferenceChecker(contractRepository, jobSheetRepository);
    }
}
