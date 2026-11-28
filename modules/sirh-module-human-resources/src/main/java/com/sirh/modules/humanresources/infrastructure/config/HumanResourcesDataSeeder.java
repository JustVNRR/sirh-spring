package com.sirh.modules.humanresources.infrastructure.config;

import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.Employee;
import com.sirh.modules.humanresources.domain.Position;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the 3 demo employees (Marie Laurent -> Julien Moreau -> Camille Dubois)
 * and their active CDI positions at Nova Conseil / Siège Paris when sirh.hr.seed-demo-data=true.
 */
@Order(30)
public class HumanResourcesDataSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(HumanResourcesDataSeeder.class);

    public static final UUID DEMO_ADMIN_EMPLOYEE_ID = UUID.fromString("01900000-0000-7000-8000-000000000001");
    public static final UUID DEMO_MANAGER_EMPLOYEE_ID = UUID.fromString("01900000-0000-7000-8000-000000000002");
    public static final UUID DEMO_EMPLOYEE_ID = UUID.fromString("01900000-0000-7000-8000-000000000003");
    public static final UUID DEMO_COMPANY_ID = UUID.fromString("01900000-0000-7000-8000-000000000101");
    public static final UUID DEMO_LOCATION_PARIS_ID = UUID.fromString("01900000-0000-7000-8000-000000000201");

    public static final UUID DEMO_ADMIN_POSITION_ID = UUID.fromString("01900000-0000-7000-8000-000000000301");
    public static final UUID DEMO_MANAGER_POSITION_ID = UUID.fromString("01900000-0000-7000-8000-000000000302");
    public static final UUID DEMO_EMPLOYEE_POSITION_ID = UUID.fromString("01900000-0000-7000-8000-000000000303");

    private final EmployeeRepository employeeRepository;
    private final PositionRepository positionRepository;
    private final IdentityUserProvisioningService identityProvisioning;
    private final OrganizationLookup organizationLookup;
    private final HumanResourcesSeedProperties seedProperties;

    public HumanResourcesDataSeeder(
            EmployeeRepository employeeRepository,
            PositionRepository positionRepository,
            IdentityUserProvisioningService identityProvisioning,
            OrganizationLookup organizationLookup,
            HumanResourcesSeedProperties seedProperties) {
        this.employeeRepository = employeeRepository;
        this.positionRepository = positionRepository;
        this.identityProvisioning = identityProvisioning;
        this.organizationLookup = organizationLookup;
        this.seedProperties = seedProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedProperties.seedDemoData()) {
            return;
        }
        Optional<OrganizationLookup.CompanySummary> company = organizationLookup.findCompanyById(DEMO_COMPANY_ID);
        Optional<OrganizationLookup.LocationSummary> location =
                organizationLookup.findLocationById(DEMO_LOCATION_PARIS_ID);
        Optional<OrganizationLookup.ContractTypeSummary> cdi = organizationLookup.findContractTypeByCode("CDI");

        if (company.isEmpty() || location.isEmpty() || cdi.isEmpty()) {
            LOGGER.warn("Skipping HR demo data seed: Organization demo prerequisites not found");
            return;
        }

        seedEmployeeIfAbsent(
                DEMO_ADMIN_EMPLOYEE_ID,
                "Marie",
                "Laurent",
                "marie-laurent",
                "admin.rh@nova-conseil.fr",
                "marie.laurent@perso.example",
                "+33610000001",
                "12 Avenue Parmentier, 75011 Paris",
                LocalDate.of(1984, 5, 14),
                "284057511122233");

        seedEmployeeIfAbsent(
                DEMO_MANAGER_EMPLOYEE_ID,
                "Julien",
                "Moreau",
                "julien-moreau",
                "manager.rh@nova-conseil.fr",
                "julien.moreau@perso.example",
                "+33610000002",
                "8 Rue Oberkampf, 75011 Paris",
                LocalDate.of(1988, 9, 22),
                "188097533344455");

        seedEmployeeIfAbsent(
                DEMO_EMPLOYEE_ID,
                "Camille",
                "Dubois",
                "camille-dubois",
                "employe.rh@nova-conseil.fr",
                "camille.dubois@perso.example",
                "+33610000003",
                "25 Rue de Charonne, 75011 Paris",
                LocalDate.of(1994, 3, 10),
                "294037555566677");

        UUID cdiId = cdi.get().id();

        seedPositionIfAbsent(
                DEMO_ADMIN_POSITION_ID,
                DEMO_ADMIN_EMPLOYEE_ID,
                cdiId,
                null,
                "Directrice des Ressources Humaines",
                "Ressources Humaines",
                "drh-nova-conseil",
                LocalDate.of(2021, 1, 4),
                new BigDecimal("78000.00"));

        seedPositionIfAbsent(
                DEMO_MANAGER_POSITION_ID,
                DEMO_MANAGER_EMPLOYEE_ID,
                cdiId,
                DEMO_ADMIN_EMPLOYEE_ID,
                "Engineering Manager",
                "Technique",
                "engineering-manager-technique",
                LocalDate.of(2022, 3, 1),
                new BigDecimal("68000.00"));

        seedPositionIfAbsent(
                DEMO_EMPLOYEE_POSITION_ID,
                DEMO_EMPLOYEE_ID,
                cdiId,
                DEMO_MANAGER_EMPLOYEE_ID,
                "Développeuse Full-Stack",
                "Technique",
                "developpeuse-full-stack-technique",
                LocalDate.of(2023, 9, 1),
                new BigDecimal("52000.00"));

        LOGGER.info("Dev HR demo data verified (Marie Laurent -> Julien Moreau -> Camille Dubois)");
    }

    private void seedEmployeeIfAbsent(
            UUID employeeId,
            String firstName,
            String lastName,
            String slug,
            String proEmail,
            String personalEmail,
            String phone,
            String address,
            LocalDate birthDate,
            String nationalId) {
        if (employeeRepository.existsById(employeeId)) {
            return;
        }
        Optional<UUID> userId = identityProvisioning.findUserIdByEmployeeId(employeeId);
        if (userId.isEmpty()) {
            return;
        }
        Employee employee = Employee.create(
                employeeId,
                userId.get(),
                DEMO_COMPANY_ID,
                firstName,
                lastName,
                slug,
                proEmail,
                personalEmail,
                phone,
                address,
                birthDate,
                nationalId);
        employeeRepository.save(employee);
    }

    private void seedPositionIfAbsent(
            UUID positionId,
            UUID employeeId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            String slug,
            LocalDate startAt,
            BigDecimal salary) {
        if (positionRepository.findById(positionId).isPresent() || !employeeRepository.existsById(employeeId)) {
            return;
        }
        Position position = Position.create(
                positionId,
                employeeId,
                DEMO_COMPANY_ID,
                DEMO_LOCATION_PARIS_ID,
                contractTypeId,
                managerId,
                jobTitle,
                department,
                slug,
                startAt,
                null,
                salary);
        positionRepository.save(position);
    }
}
