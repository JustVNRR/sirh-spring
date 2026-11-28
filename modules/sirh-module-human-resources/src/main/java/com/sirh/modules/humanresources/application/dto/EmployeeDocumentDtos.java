package com.sirh.modules.humanresources.application.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class EmployeeDocumentDtos {

    private EmployeeDocumentDtos() {}

    public record CreateEmployeeDocumentCommand(
            UUID employeeId,
            String category,
            String documentType,
            String title,
            String description,
            LocalDate rqthExpiryDate,
            String rqthWorkplaceAccommodation,
            String residentPermitNumber,
            LocalDate residentPermitExpiryDate,
            String originalFileName,
            byte[] fileBytes) {}

    public record UpdateEmployeeDocumentCommand(
            String category,
            String documentType,
            String title,
            String description,
            LocalDate rqthExpiryDate,
            String rqthWorkplaceAccommodation,
            String residentPermitNumber,
            LocalDate residentPermitExpiryDate,
            String rowVersion,
            String originalFileName,
            byte[] fileBytes) {}

    public record RqthDetailsResponse(
            LocalDate expiryDate,
            String workplaceAccommodation,
            Instant expiryReminder30SentAt,
            Instant expiryReminder7SentAt) {}

    public record ResidentPermitDetailsResponse(
            String permitNumber,
            LocalDate expiryDate,
            Instant expiryReminder30SentAt,
            Instant expiryReminder7SentAt) {}

    public record EmployeeDocumentResponse(
            UUID id,
            UUID employeeId,
            String category,
            String documentType,
            boolean sensitive,
            String title,
            String description,
            String originalFileName,
            String contentType,
            long sizeBytes,
            String sha256Hash,
            RqthDetailsResponse rqthDetails,
            ResidentPermitDetailsResponse residentPermitDetails,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            String rowVersion) {}

    public record DownloadedDocument(String fileName, String contentType, byte[] content) {}
}
