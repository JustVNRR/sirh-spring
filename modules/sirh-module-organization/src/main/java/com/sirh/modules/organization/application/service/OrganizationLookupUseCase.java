package com.sirh.modules.organization.application.service;

import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.organization.application.ports.CompanyRepository;
import com.sirh.modules.organization.application.ports.ContractTypeRepository;
import com.sirh.modules.organization.application.ports.LocationRepository;
import com.sirh.modules.organization.domain.ContractType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class OrganizationLookupUseCase implements OrganizationLookup {

    private final CompanyRepository companyRepository;
    private final LocationRepository locationRepository;
    private final ContractTypeRepository contractTypeRepository;

    public OrganizationLookupUseCase(
            CompanyRepository companyRepository,
            LocationRepository locationRepository,
            ContractTypeRepository contractTypeRepository) {
        this.companyRepository = companyRepository;
        this.locationRepository = locationRepository;
        this.contractTypeRepository = contractTypeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompanySummary> findCompanyById(UUID companyId) {
        return companyRepository
                .findById(companyId)
                .map(c -> new CompanySummary(
                        c.getId(), c.getName(), c.getSlug(), c.getSiret(), c.getCollectiveAgreement(), c.isActive()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocationSummary> findLocationById(UUID locationId) {
        return locationRepository
                .findById(locationId)
                .map(l -> new LocationSummary(
                        l.getId(), l.getCompanyId(), l.getName(), l.getSlug(), l.getCity(), l.isPublished()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContractTypeSummary> findContractTypeById(UUID contractTypeId) {
        return contractTypeRepository
                .findById(contractTypeId)
                .map(ct ->
                        new ContractTypeSummary(ct.getId(), ct.getCode(), ct.getLabel(), ct.isSystem(), ct.isActive()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContractTypeSummary> findContractTypeByCode(String code) {
        return contractTypeRepository
                .findByCode(ContractType.normalizeCode(code))
                .map(ct ->
                        new ContractTypeSummary(ct.getId(), ct.getCode(), ct.getLabel(), ct.isSystem(), ct.isActive()));
    }
}
