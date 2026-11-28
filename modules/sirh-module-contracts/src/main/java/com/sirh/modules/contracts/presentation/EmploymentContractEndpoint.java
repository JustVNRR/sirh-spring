package com.sirh.modules.contracts.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.contracts.application.dto.ContractsDtos.DownloadedPdf;
import com.sirh.modules.contracts.application.dto.ContractsDtos.EmploymentContractResponse;
import com.sirh.modules.contracts.application.dto.ContractsDtos.GenerateContractRequest;
import com.sirh.modules.contracts.application.dto.ContractsDtos.ImportContractCommand;
import com.sirh.modules.contracts.application.dto.ContractsDtos.UpdateContractCommand;
import com.sirh.modules.contracts.application.service.EmploymentContractService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
@RequestMapping("/api/v1/contracts")
public class EmploymentContractEndpoint {

    private final EmploymentContractService service;
    private final CurrentUserProvider currentUserProvider;

    public EmploymentContractEndpoint(EmploymentContractService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('contracts:read:all','contracts:read:self')")
    public PagedResult<EmploymentContractResponse> listContracts(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) UUID contractTypeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(
                employeeId,
                contractTypeId,
                status,
                search,
                PagedRequest.of(page, pageSize),
                currentUserProvider.requireCurrentUser());
    }

    @GetMapping("/by-position/{positionId}")
    @PreAuthorize("hasAnyAuthority('contracts:read:all','contracts:read:self')")
    public EmploymentContractResponse getByPosition(@PathVariable UUID positionId) {
        return service.getByPositionId(positionId, currentUserProvider.requireCurrentUser());
    }

    @GetMapping(value = "/{id}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyAuthority('contracts:read:all','contracts:read:self')")
    public ResponseEntity<byte[]> downloadContract(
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

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('contracts:write')")
    public ResponseEntity<EmploymentContractResponse> generateContract(
            @Valid @RequestBody GenerateContractRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generate(body));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('contracts:write')")
    public ResponseEntity<EmploymentContractResponse> importContract(
            @RequestParam UUID positionId,
            @RequestParam String title,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate signedAt,
            @RequestPart("file") MultipartFile file)
            throws IOException {
        ImportContractCommand cmd = new ImportContractCommand(
                positionId, title, status, signedAt, file.getOriginalFilename(), file.getBytes());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.importContract(cmd));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('contracts:write')")
    public EmploymentContractResponse updateContract(
            @PathVariable UUID id,
            @RequestParam String title,
            @RequestParam String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate signedAt,
            @RequestParam String rowVersion,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        UpdateContractCommand cmd = new UpdateContractCommand(
                title,
                status,
                signedAt,
                rowVersion,
                file == null ? null : file.getOriginalFilename(),
                file == null ? null : file.getBytes());
        return service.update(id, cmd);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('contracts:write')")
    public ResponseEntity<Void> deleteContract(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
