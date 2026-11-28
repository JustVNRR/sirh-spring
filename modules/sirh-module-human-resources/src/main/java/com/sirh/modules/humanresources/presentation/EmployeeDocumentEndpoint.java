package com.sirh.modules.humanresources.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.CreateEmployeeDocumentCommand;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.DownloadedDocument;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.EmployeeDocumentResponse;
import com.sirh.modules.humanresources.application.dto.EmployeeDocumentDtos.UpdateEmployeeDocumentCommand;
import com.sirh.modules.humanresources.application.service.EmployeeDocumentService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/employee-documents")
public class EmployeeDocumentEndpoint {

    private final EmployeeDocumentService service;
    private final CurrentUserProvider currentUserProvider;

    public EmployeeDocumentEndpoint(EmployeeDocumentService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('employee-docs:read:all','employee-docs:read:team','employee-docs:read:self')")
    public PagedResult<EmployeeDocumentResponse> listDocuments(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) List<String> documentTypes,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(
                employeeId,
                category,
                documentTypes,
                search,
                PagedRequest.of(page, pageSize),
                currentUserProvider.requireCurrentUser());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('employee-docs:read:all','employee-docs:read:team','employee-docs:read:self')")
    public EmployeeDocumentResponse getDocument(@PathVariable UUID id) {
        return service.getById(id, currentUserProvider.requireCurrentUser());
    }

    @GetMapping("/{id}/file")
    @PreAuthorize("hasAnyAuthority('employee-docs:read:all','employee-docs:read:team','employee-docs:read:self')")
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable UUID id, @RequestParam(defaultValue = "false") boolean download) {
        DownloadedDocument doc = service.downloadFile(id, currentUserProvider.requireCurrentUser());
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(doc.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .body(doc.content());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('employee-docs:write:all','employee-docs:write:self')")
    public ResponseEntity<EmployeeDocumentResponse> uploadDocument(
            @RequestParam UUID employeeId,
            @RequestParam String category,
            @RequestParam String documentType,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rqthExpiryDate,
            @RequestParam(required = false) String rqthWorkplaceAccommodation,
            @RequestParam(required = false) String residentPermitNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate residentPermitExpiryDate,
            @RequestPart("file") MultipartFile file)
            throws IOException {
        CreateEmployeeDocumentCommand cmd = new CreateEmployeeDocumentCommand(
                employeeId,
                category,
                documentType,
                title,
                description,
                rqthExpiryDate,
                rqthWorkplaceAccommodation,
                residentPermitNumber,
                residentPermitExpiryDate,
                file.getOriginalFilename(),
                file.getBytes());
        EmployeeDocumentResponse created = service.create(cmd, currentUserProvider.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('employee-docs:write:all','employee-docs:write:self')")
    public EmployeeDocumentResponse updateDocument(
            @PathVariable UUID id,
            @RequestParam String category,
            @RequestParam String documentType,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rqthExpiryDate,
            @RequestParam(required = false) String rqthWorkplaceAccommodation,
            @RequestParam(required = false) String residentPermitNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate residentPermitExpiryDate,
            @RequestParam String rowVersion,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        UpdateEmployeeDocumentCommand cmd = new UpdateEmployeeDocumentCommand(
                category,
                documentType,
                title,
                description,
                rqthExpiryDate,
                rqthWorkplaceAccommodation,
                residentPermitNumber,
                residentPermitExpiryDate,
                rowVersion,
                file == null ? null : file.getOriginalFilename(),
                file == null ? null : file.getBytes());
        return service.update(id, cmd, currentUserProvider.requireCurrentUser());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('employee-docs:write:all','employee-docs:write:self')")
    public ResponseEntity<Void> deleteDocument(@PathVariable UUID id) {
        service.delete(id, currentUserProvider.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }
}
