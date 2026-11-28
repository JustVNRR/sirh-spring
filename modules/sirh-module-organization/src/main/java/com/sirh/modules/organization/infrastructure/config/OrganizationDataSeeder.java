package com.sirh.modules.organization.infrastructure.config;

import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.application.ports.ContractTypeRepository;
import com.sirh.modules.organization.application.ports.LocationRepository;
import com.sirh.modules.organization.domain.Company;
import com.sirh.modules.organization.domain.ContractType;
import com.sirh.modules.organization.domain.Location;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

/**
 * Always seeds the 4 system contract types (CDI, CDD, APPRENTISSAGE, CONTRAT_PRO).
 * Seeds Nova Conseil company and Siège Paris location only when sirh.organization.seed-demo-data=true (dev).
 */
@Order(20)
public class OrganizationDataSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrganizationDataSeeder.class);

    public static final UUID DEMO_COMPANY_ID = UUID.fromString("01900000-0000-7000-8000-000000000101");
    public static final UUID DEMO_LOCATION_PARIS_ID = UUID.fromString("01900000-0000-7000-8000-000000000201");

    private final ContractTypeRepository contractTypeRepository;
    private final CompanyRepository companyRepository;
    private final LocationRepository locationRepository;
    private final OrganizationSeedProperties seedProperties;

    public OrganizationDataSeeder(
            ContractTypeRepository contractTypeRepository,
            CompanyRepository companyRepository,
            LocationRepository locationRepository,
            OrganizationSeedProperties seedProperties) {
        this.contractTypeRepository = contractTypeRepository;
        this.companyRepository = companyRepository;
        this.locationRepository = locationRepository;
        this.seedProperties = seedProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedSystemContractTypes();
        if (seedProperties.seedDemoData()) {
            seedDemoOrganization();
        }
    }

    private void seedSystemContractTypes() {
        Map<String, String> systemTypes = new LinkedHashMap<>();
        systemTypes.put("CDI", "Contrat à Durée Indéterminée");
        systemTypes.put("CDD", "Contrat à Durée Déterminée");
        systemTypes.put("APPRENTISSAGE", "Contrat d'Apprentissage");
        systemTypes.put("CONTRAT_PRO", "Contrat de Professionnalisation");

        for (Map.Entry<String, String> entry : systemTypes.entrySet()) {
            if (!contractTypeRepository.existsByCode(entry.getKey())) {
                contractTypeRepository.save(ContractType.createSystem(entry.getKey(), entry.getValue()));
            }
        }
    }

    private void seedDemoOrganization() {
        if (companyRepository.findById(DEMO_COMPANY_ID).isEmpty()
                && !companyRepository.existsBySiret("73282932000074")) {
            Company nova = Company.create(
                    DEMO_COMPANY_ID,
                    "Nova Conseil",
                    "nova-conseil",
                    "73282932000074",
                    Company.DEFAULT_COLLECTIVE_AGREEMENT,
                    "42 Rue de la République",
                    "75011",
                    "Paris",
                    "France");
            companyRepository.save(nova);
        }

        if (locationRepository.findById(DEMO_LOCATION_PARIS_ID).isEmpty()
                && companyRepository.findById(DEMO_COMPANY_ID).isPresent()) {
            Location paris = Location.create(
                    DEMO_LOCATION_PARIS_ID,
                    DEMO_COMPANY_ID,
                    "Siège Paris",
                    "siege-paris",
                    "42 Rue de la République",
                    "75011",
                    "Paris",
                    "France",
                    "#0F172A",
                    true);
            locationRepository.save(paris);
        }
        LOGGER.info("Dev organization demo data verified (Nova Conseil — Siège Paris)");
    }
}
