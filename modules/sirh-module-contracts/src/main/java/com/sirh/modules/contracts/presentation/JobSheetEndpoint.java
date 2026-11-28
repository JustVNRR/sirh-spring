package com.sirh.modules.contracts.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.modules.contracts.application.dto.ContractsDtos.CreateJobSheetCommand;
import com.sirh.modules.contracts.application.dto.ContractsDtos.DownloadedPdf;
import com.sirh.modules.contracts.application.dto.ContractsDtos.JobSheetResponse;
import com.sirh.modules.contracts.application.dto.ContractsDtos.UpdateJobSheetCommand;
import com.sirh.modules.contracts.application.service.JobSheetService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
@RequestMapping("/api/v1/job-sheets")
public class JobSheetEndpoint {

    private final JobSheetService service;
    private final CurrentUserProvider currentUserProvider;

    public JobSheetEndpoint(JobSheetService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/by-position/{positionId}")
    @PreAuthorize("hasAnyAuthority('jobsheets:read:all','jobsheets:read:team','jobsheets:read:self')")
    public JobSheetResponse getByPosition(@PathVariable UUID positionId) {
        return service.getByPositionId(positionId, currentUserProvider.requireCurrentUser());
    }

    @GetMapping(value = "/{id}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyAuthority('jobsheets:read:all','jobsheets:read:team','jobsheets:read:self')")
    public ResponseEntity<byte[]> downloadJobSheet(
            @PathVariable UUID id, @RequestParam(defaultValue = "false") boolean download) {
        DownloadedPdf pdf = service.downloadFile(id, currentUserProvider.requireCurrentUser());
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(pdf.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf.content());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('jobsheets:write')")
    public ResponseEntity<JobSheetResponse> createJobSheet(
            @RequestParam UUID positionId,
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestPart("file") MultipartFile file)
            throws IOException {
        CreateJobSheetCommand cmd =
                new CreateJobSheetCommand(positionId, title, summary, file.getOriginalFilename(), file.getBytes());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(cmd));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('jobsheets:write')")
    public JobSheetResponse updateJobSheet(
            @PathVariable UUID id,
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestParam String rowVersion,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        UpdateJobSheetCommand cmd = new UpdateJobSheetCommand(
                title,
                summary,
                rowVersion,
                file == null ? null : file.getOriginalFilename(),
                file == null ? null : file.getBytes());
        return service.update(id, cmd);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('jobsheets:write')")
    public ResponseEntity<Void> deleteJobSheet(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
