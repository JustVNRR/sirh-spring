package com.sirh.modules.humanresources.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.domain.ErrorType;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreateEmergencyContactRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreateEmployeeRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreatePositionRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmployeeDetailResponse;
import com.sirh.modules.humanresources.application.ports.EmergencyContactRepository;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.application.ports.PositionRepository;
import com.sirh.modules.humanresources.domain.Employee;
import com.sirh.modules.humanresources.domain.Position;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HumanResourcesServicesTest {

    @Test
    void professionalEmailNormalizationAndCollisionSuffix() {
        assertThat(Employee.buildProfessionalEmail("Éléonore", "D'Artagnan-Bêta", "Nova Conseil", 1))
                .isEqualTo("edartagnanbeta@nova-conseil.fr");
        assertThat(Employee.buildProfessionalEmail("Éléonore", "D'Artagnan-Bêta", "Nova Conseil", 2))
                .isEqualTo("edartagnanbeta2@nova-conseil.fr");

        String longLastName = "a".repeat(80);
        String email = Employee.buildProfessionalEmail("Jean", longLastName, "nova-conseil", 12);
        String localPart = email.substring(0, email.indexOf('@'));
        assertThat(localPart.length()).isLessThanOrEqualTo(64);
        assertThat(localPart).endsWith("12");
    }

    @Test
    void managerProjectionStripsSensitivePiiWhileSelfAndHrKeepIt() {
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        PositionRepository posRepo = mock(PositionRepository.class);
        OrganizationLookup orgLookup = mock(OrganizationLookup.class);
        IdentityUserProvisioningService identity = mock(IdentityUserProvisioningService.class);

        UUID empId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        Employee target = Employee.create(
                empId,
                userId,
                companyId,
                "Camille",
                "Dubois",
                "camille-dubois",
                "cdubois@nova-conseil.fr",
                "camille@perso.fr",
                "+33600000001",
                "10 Rue de Paris",
                LocalDate.of(1995, 2, 10),
                "295027500011122");

        Position activePos = Position.create(
                UUID.randomUUID(),
                empId,
                companyId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                managerId,
                "Dev",
                "Technique",
                "dev-technique",
                LocalDate.now().minusMonths(6),
                null,
                new BigDecimal("50000.00"));

        when(empRepo.findById(empId)).thenReturn(Optional.of(target));
        when(posRepo.findActiveByEmployeeIdOn(eq(empId), any())).thenReturn(Optional.of(activePos));
        when(identity.getRoleCodesByUserId(userId)).thenReturn(Set.of("EMPLOYEE"));

        EmployeeService service = new EmployeeService(empRepo, posRepo, orgLookup, identity);

        CurrentUser managerUser = new CurrentUser(
                UUID.randomUUID(), managerId, "mgr@nova.fr", Set.of("MANAGER"), Set.of("employees:read:team"));
        EmployeeDetailResponse managerView = service.getById(empId, managerUser);
        assertThat(managerView.nationalId()).isNull();
        assertThat(managerView.personalEmail()).isNull();
        assertThat(managerView.personalPhone()).isNull();
        assertThat(managerView.address()).isNull();
        assertThat(managerView.professionalEmail()).isEqualTo("cdubois@nova-conseil.fr");

        CurrentUser hrUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "hr@nova.fr", Set.of("HR"), Set.of("employees:read:all"));
        EmployeeDetailResponse hrView = service.getById(empId, hrUser);
        assertThat(hrView.nationalId()).isEqualTo("295027500011122");
        assertThat(hrView.personalEmail()).isEqualTo("camille@perso.fr");

        CurrentUser outsider = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "other@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("employees:read:self"));
        assertThatThrownBy(() -> service.getById(empId, outsider))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);
    }

    @Test
    void createEmployeeGeneratesNextNumericSuffixOnEmailCollision() {
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        PositionRepository posRepo = mock(PositionRepository.class);
        OrganizationLookup orgLookup = mock(OrganizationLookup.class);
        IdentityUserProvisioningService identity = mock(IdentityUserProvisioningService.class);

        UUID companyId = UUID.randomUUID();
        when(orgLookup.findCompanyById(companyId))
                .thenReturn(Optional.of(new OrganizationLookup.CompanySummary(
                        companyId, "Nova Conseil", "nova-conseil", "73282932000074", "Syntec", true)));
        when(empRepo.existsBySlug("camille-dubois")).thenReturn(false);
        when(empRepo.existsByProfessionalEmailIgnoreCase("cdubois@nova-conseil.fr"))
                .thenReturn(true);
        when(empRepo.existsByProfessionalEmailIgnoreCase("cdubois2@nova-conseil.fr"))
                .thenReturn(false);
        when(identity.emailExists("cdubois2@nova-conseil.fr")).thenReturn(false);
        when(identity.createUserAccount(any(), eq("cdubois2@nova-conseil.fr"), any(), any(), any()))
                .thenReturn(new IdentityUserProvisioningService.ProvisionedUser(
                        UUID.randomUUID(), "cdubois2@nova-conseil.fr", Set.of("EMPLOYEE")));
        when(empRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EmployeeService service = new EmployeeService(empRepo, posRepo, orgLookup, identity);
        CurrentUser hrUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "hr@nova.fr", Set.of("HR"), Set.of("employees:write"));

        EmployeeDetailResponse created = service.create(
                new CreateEmployeeRequest(
                        companyId,
                        "Camille",
                        "Dubois",
                        null,
                        null,
                        null,
                        LocalDate.of(1995, 1, 1),
                        null,
                        "StrongPass#2026!",
                        Set.of("EMPLOYEE")),
                hrUser);

        assertThat(created.professionalEmail()).isEqualTo("cdubois2@nova-conseil.fr");
    }

    @Test
    void emergencyContactEnforcesMaximumTwoPerEmployee() {
        EmergencyContactRepository contactRepo = mock(EmergencyContactRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        UUID empId = UUID.randomUUID();

        when(empRepo.existsById(empId)).thenReturn(true);
        when(contactRepo.countByEmployeeId(empId)).thenReturn(2L);

        EmergencyContactService service = new EmergencyContactService(contactRepo, empRepo);
        CurrentUser self = new CurrentUser(
                UUID.randomUUID(), empId, "c@nova.fr", Set.of("EMPLOYEE"), Set.of("emergency-contacts:write:self"));

        assertThatThrownBy(() -> service.create(
                        empId,
                        new CreateEmergencyContactRequest("Paul", "Dubois", "Frère", "+33611111111", null, null),
                        self))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.UNPROCESSABLE_ENTITY);
    }

    @Test
    void positionValidatesDatesSelfManagerAndDeleteReference() {
        PositionRepository posRepo = mock(PositionRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        OrganizationLookup orgLookup = mock(OrganizationLookup.class);

        UUID empId = UUID.randomUUID();
        UUID posId = UUID.randomUUID();
        when(empRepo.existsById(empId)).thenReturn(true);

        PositionService service = new PositionService(posRepo, empRepo, orgLookup, List.of(id -> id.equals(posId)));

        assertThatThrownBy(() -> service.create(new CreatePositionRequest(
                        empId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null,
                        "Dev",
                        "Technique",
                        LocalDate.of(2025, 5, 1),
                        LocalDate.of(2025, 4, 1),
                        new BigDecimal("45000"))))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.VALIDATION);

        assertThatThrownBy(() -> service.create(new CreatePositionRequest(
                        empId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        empId,
                        "Dev",
                        "Technique",
                        LocalDate.of(2025, 5, 1),
                        null,
                        new BigDecimal("45000"))))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.VALIDATION);

        Position existing = Position.create(
                posId,
                empId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                "Dev",
                "Technique",
                "dev-technique",
                LocalDate.of(2024, 1, 1),
                null,
                null);
        when(posRepo.findById(posId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.delete(posId))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).getError().type())
                .isEqualTo(ErrorType.CONFLICT);
    }
}
