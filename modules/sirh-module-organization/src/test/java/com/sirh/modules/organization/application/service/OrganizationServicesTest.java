package com.sirh.modules.organization.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.domain.ErrorType;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateCompanyRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateContractTypeRequest;
import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.application.ports.ContractTypeRepository;
import com.sirh.modules.organization.application.ports.LocationRepository;
import com.sirh.modules.organization.domain.Company;
import com.sirh.modules.organization.domain.ContractType;
import com.sirh.modules.organization.domain.Location;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrganizationServicesTest {

    @Test
    void companyCreationShouldValidateSiretAndDefaultToSyntec() {
        CompanyRepository repo = mock(CompanyRepository.class);
        when(repo.existsBySiret("73282932000074")).thenReturn(false);
        when(repo.existsBySlug("acme-labs")).thenReturn(false);
        when(repo.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

        CompanyService svc = new CompanyService(repo);
        var created =
                svc.create(new CreateCompanyRequest("Acme Labs", "732 829 320 00074", null, null, null, "Lyon", null));

        assertThat(created.siret()).isEqualTo("73282932000074");
        assertThat(created.collectiveAgreement()).isEqualTo("Syntec");
        assertThat(created.slug()).isEqualTo("acme-labs");

        assertThatThrownBy(() -> svc.create(
                        new CreateCompanyRequest("Bad Siret", "11111111111111", null, null, null, null, null)))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.VALIDATION);
    }

    @Test
    void locationDeletionShouldReturn409WhenReferenced() {
        LocationRepository locRepo = mock(LocationRepository.class);
        CompanyRepository compRepo = mock(CompanyRepository.class);
        UUID locId = UUID.randomUUID();
        when(locRepo.findById(locId))
                .thenReturn(Optional.of(Location.create(
                        locId, UUID.randomUUID(), "Lyon", "lyon", null, null, "Lyon", "France", "#112233", true)));

        LocationService svc = new LocationService(locRepo, compRepo, List.of(id -> id.equals(locId)));

        assertThatThrownBy(() -> svc.delete(locId))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.CONFLICT);
    }

    @Test
    void systemContractTypeCannotChangeCodeOrBeDeleted() {
        ContractTypeRepository repo = mock(ContractTypeRepository.class);
        ContractType cdi = ContractType.createSystem("CDI", "Contrat à Durée Indéterminée");
        when(repo.findById(cdi.getId())).thenReturn(Optional.of(cdi));

        ContractTypeService svc = new ContractTypeService(repo, List.of());

        assertThatThrownBy(() -> svc.update(cdi.getId(), new UpdateContractTypeRequest("CDI_NEW", "Label", true, "0")))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);

        assertThatThrownBy(() -> svc.delete(cdi.getId()))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).getError().type())
                .isEqualTo(ErrorType.FORBIDDEN);
    }
}
