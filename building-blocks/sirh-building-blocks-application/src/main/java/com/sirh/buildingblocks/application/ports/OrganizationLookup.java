package com.sirh.buildingblocks.application.ports;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationLookup {

    Optional<CompanySummary> findCompanyById(UUID companyId);

    Optional<LocationSummary> findLocationById(UUID locationId);

    Optional<ContractTypeSummary> findContractTypeById(UUID contractTypeId);

    Optional<ContractTypeSummary> findContractTypeByCode(String code);

    record CompanySummary(
            UUID id, String name, String slug, String siret, String collectiveAgreement, boolean active) {}

    record LocationSummary(UUID id, UUID companyId, String name, String slug, String city, boolean published) {}

    record ContractTypeSummary(UUID id, String code, String label, boolean system, boolean active) {}
}
