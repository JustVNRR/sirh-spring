package com.sirh.modules.health.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.health.application.dto.HealthDtos.DownloadedHealthFile;
import com.sirh.modules.health.application.dto.HealthDtos.MedicalVisitResponse;
import com.sirh.modules.health.application.service.MedicalVisitService;
import com.sirh.modules.health.domain.MedicalVisitType;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/medical-visits")
@Tag(name = "Medical Visits", description = "Occupational health visits protected by medical secrecy ABAC")
public class MedicalVisitEndpoint {

    private final MedicalVisitService service;
    private final CurrentUserProvider currentUserProvider;

    public MedicalVisitEndpoint(MedicalVisitService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('medical-visits:read:all', 'medical-visits:read:self')")
    public PagedResult<MedicalVisitResponse> list(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) MedicalVisitType visitType,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Boolean carriedOut,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(
                currentUserProvider.getRequiredCurrentUser(),
                employeeId,
                visitType,
                fromDate,
                toDate,
                carriedOut,
                PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('medical-visits:read:all', 'medical-visits:read:self')")
    public MedicalVisitResponse getById(@PathVariable UUID id) {
        return service.getById(currentUserProvider.getRequiredCurrentUser(), id);
    }

    @GetMapping("/{id}/convocation-file")
    @PreAuthorize("hasAnyAuthority('medical-visits:read:all', 'medical-visits:read:self')")
    public ResponseEntity<byte[]> downloadConvocation(@PathVariable UUID id) {
        return toFileResponse(service.downloadConvocation(currentUserProvider.getRequiredCurrentUser(), id));
    }

    @GetMapping("/{id}/report-file")
    @PreAuthorize("hasAnyAuthority('medical-visits:read:all', 'medical-visits:read:self')")
    public ResponseEntity<byte[]> downloadReport(@PathVariable UUID id) {
        return toFileResponse(service.downloadReport(currentUserProvider.getRequiredCurrentUser(), id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('medical-visits:write')")
    public ResponseEntity<MedicalVisitResponse> create(
            @RequestParam UUID employeeId,
            @RequestParam MedicalVisitType visitType,
            @RequestParam Instant scheduledAtUtc,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String doctorName,
            @RequestParam(defaultValue = "false") boolean carriedOut,
            @RequestParam(required = false) Instant carriedOutAtUtc,
            @RequestParam(required = false) String notes,
            @RequestPart(value = "convocationFile", required = false) MultipartFile convocationFile,
            @RequestPart(value = "reportFile", required = false) MultipartFile reportFile)
            throws IOException {
        byte[] convBytes = convocationFile != null ? convocationFile.getBytes() : null;
        String convName = convocationFile != null ? convocationFile.getOriginalFilename() : null;
        byte[] repBytes = (reportFile != null && !reportFile.isEmpty()) ? reportFile.getBytes() : null;
        String repName = (reportFile != null && !reportFile.isEmpty()) ? reportFile.getOriginalFilename() : null;

        MedicalVisitResponse created = service.create(
                employeeId,
                visitType,
                scheduledAtUtc,
                location,
                doctorName,
                carriedOut,
                carriedOutAtUtc,
                notes,
                convName,
                convBytes,
                repName,
                repBytes);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('medical-visits:write')")
    public MedicalVisitResponse update(
            @PathVariable UUID id,
            @RequestParam MedicalVisitType visitType,
            @RequestParam Instant scheduledAtUtc,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String doctorName,
            @RequestParam(defaultValue = "false") boolean carriedOut,
            @RequestParam(required = false) Instant carriedOutAtUtc,
            @RequestParam(required = false) String notes,
            @RequestParam long rowVersion,
            @RequestPart(value = "convocationFile", required = false) MultipartFile convocationFile,
            @RequestPart(value = "reportFile", required = false) MultipartFile reportFile)
            throws IOException {
        byte[] convBytes =
                (convocationFile != null && !convocationFile.isEmpty()) ? convocationFile.getBytes() : null;
        String convName = (convocationFile != null && !convocationFile.isEmpty())
                ? convocationFile.getOriginalFilename()
                : null;
        byte[] repBytes = (reportFile != null && !reportFile.isEmpty()) ? reportFile.getBytes() : null;
        String repName = (reportFile != null && !reportFile.isEmpty()) ? reportFile.getOriginalFilename() : null;

        return service.update(
                id,
                visitType,
                scheduledAtUtc,
                location,
                doctorName,
                carriedOut,
                carriedOutAtUtc,
                notes,
                rowVersion,
                convName,
                convBytes,
                repName,
                repBytes);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('medical-visits:write')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<byte[]> toFileResponse(DownloadedHealthFile file) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build());
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(file.content(), headers, HttpStatus.OK);
    }
}
