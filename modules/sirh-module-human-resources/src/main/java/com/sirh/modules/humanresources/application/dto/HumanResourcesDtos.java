package com.sirh.modules.humanresources.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public final class HumanResourcesDtos {

    private HumanResourcesDtos() {}

    public record CreateEmployeeRequest(
            @NotNull UUID companyId,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Email @Size(max = 255) String personalEmail,
            @Size(max = 30) String personalPhone,
            @Size(max = 255) String address,
            LocalDate birthDate,
            @Size(max = 50) String nationalId,
            @NotBlank @Size(min = 12, max = 128) String initialPassword,
            @NotEmpty Set<String> roles) {}

    public record UpdateEmployeeRequest(
            @NotNull UUID companyId,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Email @Size(max = 255) String personalEmail,
            @Size(max = 30) String personalPhone,
            @Size(max = 255) String address,
            LocalDate birthDate,
            @Size(max = 50) String nationalId,
            @NotEmpty Set<String> roles,
            @NotBlank String rowVersion) {}

    public record ActivePositionSummaryDto(
            UUID id,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            LocalDate startAt,
            LocalDate endAt) {}

    public record EmployeeListItemResponse(
            UUID id,
            UUID userId,
            UUID companyId,
            String firstName,
            String lastName,
            String slug,
            String professionalEmail,
            boolean active,
            Set<String> roles,
            ActivePositionSummaryDto activePosition,
            String rowVersion) {}

    public record EmployeeDetailResponse(
            UUID id,
            UUID userId,
            UUID companyId,
            String firstName,
            String lastName,
            String slug,
            String professionalEmail,
            String personalEmail,
            String personalPhone,
            String address,
            LocalDate birthDate,
            String nationalId,
            boolean active,
            Set<String> roles,
            ActivePositionSummaryDto activePosition,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record CreateEmergencyContactRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Size(max = 80) String relationship,
            @NotBlank @Size(max = 30) String phoneNumber,
            @Size(max = 30) String secondaryPhone,
            @Email @Size(max = 255) String email) {}

    public record UpdateEmergencyContactRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Size(max = 80) String relationship,
            @NotBlank @Size(max = 30) String phoneNumber,
            @Size(max = 30) String secondaryPhone,
            @Email @Size(max = 255) String email,
            @NotBlank String rowVersion) {}

    public record EmergencyContactResponse(
            UUID id,
            UUID employeeId,
            String firstName,
            String lastName,
            String relationship,
            String phoneNumber,
            String secondaryPhone,
            String email,
            String rowVersion) {}

    public record CreatePositionRequest(
            @NotNull UUID employeeId,
            @NotNull UUID companyId,
            @NotNull UUID locationId,
            @NotNull UUID contractTypeId,
            UUID managerId,
            @NotBlank @Size(max = 120) String jobTitle,
            @NotBlank @Size(max = 100) String department,
            @NotNull LocalDate startAt,
            LocalDate endAt,
            @DecimalMin("0.00") BigDecimal annualGrossSalary) {}

    public record UpdatePositionRequest(
            @NotNull UUID companyId,
            @NotNull UUID locationId,
            @NotNull UUID contractTypeId,
            UUID managerId,
            @NotBlank @Size(max = 120) String jobTitle,
            @NotBlank @Size(max = 100) String department,
            @NotNull LocalDate startAt,
            LocalDate endAt,
            @DecimalMin("0.00") BigDecimal annualGrossSalary,
            @NotBlank String rowVersion) {}

    public record PositionResponse(
            UUID id,
            UUID employeeId,
            UUID companyId,
            UUID locationId,
            UUID contractTypeId,
            UUID managerId,
            String jobTitle,
            String department,
            String slug,
            LocalDate startAt,
            LocalDate endAt,
            BigDecimal annualGrossSalary,
            boolean active,
            String rowVersion) {}
}
