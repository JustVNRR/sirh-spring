package com.sirh.modules.contracts.presentation;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.contracts.application.dto.ContractsDtos.ContractModelResponse;
import com.sirh.modules.contracts.application.dto.ContractsDtos.CreateContractModelRequest;
import com.sirh.modules.contracts.application.dto.ContractsDtos.DownloadedPdf;
import com.sirh.modules.contracts.application.dto.ContractsDtos.PreviewContractModelRequest;
import com.sirh.modules.contracts.application.dto.ContractsDtos.TemplateVariableSpec;
import com.sirh.modules.contracts.application.dto.ContractsDtos.UpdateContractModelRequest;
import com.sirh.modules.contracts.application.service.ContractModelService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/contract-models")
public class ContractModelEndpoint {

    private final ContractModelService service;

    public ContractModelEndpoint(ContractModelService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('contract-models:read')")
    public PagedResult<ContractModelResponse> listModels(
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) UUID contractTypeId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(companyId, contractTypeId, active, search, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/variables")
    @PreAuthorize("hasAuthority('contract-models:read')")
    public List<TemplateVariableSpec> listVariables() {
        return service.listVariables();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('contract-models:read')")
    public ContractModelResponse getModel(@PathVariable UUID id) {
        return service.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('contract-models:write')")
    public ResponseEntity<ContractModelResponse> createModel(@Valid @RequestBody CreateContractModelRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('contract-models:write')")
    public ContractModelResponse updateModel(
            @PathVariable UUID id, @Valid @RequestBody UpdateContractModelRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('contract-models:write')")
    public ResponseEntity<Void> deleteModel(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/preview", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyAuthority('contract-models:read','contracts:write')")
    public ResponseEntity<byte[]> previewModel(
            @PathVariable UUID id, @RequestBody(required = false) PreviewContractModelRequest body) {
        DownloadedPdf pdf = service.preview(id, body);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(pdf.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf.content());
    }
}
