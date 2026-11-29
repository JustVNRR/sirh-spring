package com.sirh.modules.organization.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class OrganizationDtos {

    private OrganizationDtos() {}

    public record CreateCompanyRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 20) String siret,
            @Size(max = 120) String collectiveAgreement,
            @Size(max = 255) String address,
            @Size(max = 20) String postalCode,
            @Size(max = 100) String city,
            @Size(max = 100) String country) {}

    public record UpdateCompanyRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 20) String siret,
            @Size(max = 120) String collectiveAgreement,
            @Size(max = 255) String address,
            @Size(max = 20) String postalCode,
            @Size(max = 100) String city,
            @Size(max = 100) String country,
            @NotBlank String rowVersion) {}

    public record UpdateCompanyStatusRequest(@NotNull Boolean active) {}

    public record CompanyResponse(
            UUID id,
            String name,
            String slug,
            String siret,
            String collectiveAgreement,
            String address,
            String postalCode,
            String city,
            String country,
            boolean active,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record CreateLocationRequest(
            @NotNull UUID companyId,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 255) String address,
            @Size(max = 20) String postalCode,
            @Size(max = 100) String city,
            @Size(max = 100) String country,
            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "colorCode must match #RRGGBB") String colorCode,
            Boolean published) {}

    public record UpdateLocationRequest(
            @NotNull UUID companyId,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 255) String address,
            @Size(max = 20) String postalCode,
            @Size(max = 100) String city,
            @Size(max = 100) String country,
            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "colorCode must match #RRGGBB") String colorCode,
            @NotNull Boolean published,
            @NotBlank String rowVersion) {}

    public record LocationResponse(
            UUID id,
            UUID companyId,
            String name,
            String slug,
            String address,
            String postalCode,
            String city,
            String country,
            String colorCode,
            boolean published,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record CreateContractTypeRequest(
            @NotBlank
                    @Size(max = 50)
                    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Code must be alphanumeric, underscore, or hyphen")
                    String code,
            @NotBlank @Size(max = 120) String label,
            Boolean active) {}

    public record UpdateContractTypeRequest(
            @NotBlank
                    @Size(max = 50)
                    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Code must be alphanumeric, underscore, or hyphen")
                    String code,
            @NotBlank @Size(max = 120) String label,
            @NotNull Boolean active,
            @NotBlank String rowVersion) {}

    public record ContractTypeResponse(
            UUID id,
            String code,
            String label,
            boolean isSystem,
            boolean active,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record DepartmentResponse(String code, String label) {}
}
