package com.sirh.modules.internallife.application.dto;

import com.sirh.modules.internallife.domain.CommonDocumentCategory;
import com.sirh.modules.internallife.domain.RseIdeaStatus;
import com.sirh.modules.internallife.domain.StaffRepresentativeRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class InternalLifeDtos {

    private InternalLifeDtos() {}

    public record DownloadedInternalFile(String fileName, String contentType, byte[] content) {}

    public record CommonDocumentResponse(
            UUID id,
            UUID companyId,
            UUID contractTypeId,
            CommonDocumentCategory category,
            String title,
            String description,
            boolean isWelcomeKit,
            boolean archived,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            long rowVersion) {}

    public record ArchiveCommonDocumentRequest(boolean archived) {}

    public record CreateStaffRepresentativeRequest(
            @NotNull UUID companyId,
            UUID employeeId,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 50) String phone,
            @NotNull StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            @Size(max = 1000) String notes) {}

    public record UpdateStaffRepresentativeRequest(
            @NotNull UUID companyId,
            UUID employeeId,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 50) String phone,
            @NotNull StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            @Size(max = 1000) String notes,
            long rowVersion) {}

    public record StaffRepresentativeResponse(
            UUID id,
            UUID companyId,
            UUID employeeId,
            String firstName,
            String lastName,
            String email,
            String phone,
            StaffRepresentativeRole role,
            boolean harassmentAdvisor,
            LocalDate mandateStartDate,
            LocalDate mandateEndDate,
            String notes,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            long rowVersion) {}

    public record RseAttachmentMetadata(
            String originalFileName, String contentType, long sizeBytes, String sha256Hash) {}

    public record RseIdeaResponse(
            UUID id,
            UUID authorEmployeeId,
            UUID locationId,
            String title,
            String description,
            RseIdeaStatus status,
            String hrComment,
            UUID treatedByUserId,
            Instant treatedAtUtc,
            RseAttachmentMetadata attachment,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            long rowVersion) {}

    public record TreatRseIdeaRequest(
            @NotNull RseIdeaStatus status, @Size(max = 2000) String hrComment) {}
}
