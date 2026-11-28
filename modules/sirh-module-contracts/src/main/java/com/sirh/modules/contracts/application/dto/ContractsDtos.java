package com.sirh.modules.contracts.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ContractsDtos {

    private ContractsDtos() {}

    public record TemplateVariableSpec(String key, String category, String description, String example) {}

    public record CreateContractModelRequest(
            @NotNull UUID companyId,
            @NotNull UUID contractTypeId,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @NotBlank String templateContent,
            Boolean active) {}

    public record UpdateContractModelRequest(
            @NotNull UUID companyId,
            @NotNull UUID contractTypeId,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @NotBlank String templateContent,
            boolean active,
            @NotBlank String rowVersion) {}

    public record ContractModelResponse(
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            String name,
            String slug,
            String description,
            String templateContent,
            boolean active,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record PreviewContractModelRequest(UUID positionId, UUID employeeId) {}

    public record GenerateContractRequest(
            @NotNull UUID contractModelId,
            @NotNull UUID positionId,
            @Size(max = 200) String title) {}

    public record ImportContractCommand(
            UUID positionId,
            String title,
            String status,
            LocalDate signedAt,
            String originalFileName,
            byte[] fileBytes) {}

    public record UpdateContractCommand(
            String title,
            String status,
            LocalDate signedAt,
            String rowVersion,
            String originalFileName,
            byte[] fileBytes) {}

    public record EmploymentContractResponse(
            UUID id,
            UUID positionId,
            UUID employeeId,
            UUID contractTypeId,
            UUID contractModelId,
            String title,
            String status,
            LocalDate signedAt,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            boolean generated,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record CreateJobSheetCommand(
            UUID positionId,
            String title,
            String summary,
            String originalFileName,
            byte[] fileBytes) {}

    public record UpdateJobSheetCommand(
            String title,
            String summary,
            String rowVersion,
            String originalFileName,
            byte[] fileBytes) {}

    public record JobSheetResponse(
            UUID id,
            UUID positionId,
            UUID employeeId,
            String title,
            String summary,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record DownloadedPdf(String fileName, byte[] content) {}
}
