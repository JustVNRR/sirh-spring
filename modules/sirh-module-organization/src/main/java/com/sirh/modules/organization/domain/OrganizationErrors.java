package com.sirh.modules.organization.domain;

import com.sirh.buildingblocks.domain.DomainError;

public final class OrganizationErrors {

    private OrganizationErrors() {}

    public static DomainError companyNotFound() {
        return DomainError.notFound("organization.company_not_found", "Company was not found.");
    }

    public static DomainError invalidSiret() {
        return DomainError.validation(
                "organization.invalid_siret", "SIRET must be a valid 14-digit French SIRET passing Luhn validation.");
    }

    public static DomainError duplicateSiret() {
        return DomainError.conflict("organization.duplicate_siret", "A company with this SIRET already exists.");
    }

    public static DomainError locationNotFound() {
        return DomainError.notFound("organization.location_not_found", "Location was not found.");
    }

    public static DomainError invalidColorCode() {
        return DomainError.validation(
                "organization.invalid_color_code", "Location colorCode must match hex format #RRGGBB.");
    }

    public static DomainError locationReferenced() {
        return DomainError.conflict(
                "organization.location_in_use",
                "Location cannot be deleted because it is referenced by active positions or RSE ideas.");
    }

    public static DomainError contractTypeNotFound() {
        return DomainError.notFound("organization.contract_type_not_found", "Contract type was not found.");
    }

    public static DomainError duplicateContractTypeCode() {
        return DomainError.conflict(
                "organization.duplicate_contract_type_code", "A contract type with this code already exists.");
    }

    public static DomainError systemContractTypeCodeImmutable() {
        return DomainError.forbidden(
                "organization.system_contract_type_code_immutable",
                "Cannot change the code of a system contract type.");
    }

    public static DomainError systemContractTypeProtected() {
        return DomainError.forbidden(
                "organization.system_contract_type_protected",
                "System contract types cannot be deleted.");
    }

    public static DomainError contractTypeReferenced() {
        return DomainError.conflict(
                "organization.contract_type_in_use",
                "Contract type cannot be deleted because it is referenced by positions or documents.");
    }

    public static DomainError concurrencyConflict() {
        return DomainError.conflict(
                "concurrency.conflict",
                "The resource was modified by another request. Reload and retry with the latest rowVersion.");
    }
}
