package com.sirh.modules.internallife.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.DownloadedInternalFile;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.RseIdeaResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.TreatRseIdeaRequest;
import com.sirh.modules.internallife.application.service.RseIdeaService;
import com.sirh.modules.internallife.domain.RseIdeaStatus;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/rse-ideas")
@Tag(name = "RSE Idea Box", description = "Employee CSR/RSE proposals with encrypted optional attachments and HR review")
public class RseIdeaEndpoint {

    private final RseIdeaService service;
    private final CurrentUserProvider currentUserProvider;

    public RseIdeaEndpoint(RseIdeaService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('rse:read:all', 'rse:read:self', 'rse:treat')")
    public PagedResult<RseIdeaResponse> list(
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) RseIdeaStatus status,
            @RequestParam(required = false) Boolean mineOnly,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(
                currentUserProvider.getRequiredCurrentUser(),
                locationId,
                status,
                mineOnly,
                PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('rse:read:all', 'rse:read:self', 'rse:treat')")
    public RseIdeaResponse getById(@PathVariable UUID id) {
        return service.getById(currentUserProvider.getRequiredCurrentUser(), id);
    }

    @GetMapping("/{id}/file")
    @PreAuthorize("hasAnyAuthority('rse:read:all', 'rse:read:self', 'rse:treat')")
    public ResponseEntity<byte[]> downloadAttachment(@PathVariable UUID id) {
        DownloadedInternalFile file = service.downloadAttachment(currentUserProvider.getRequiredCurrentUser(), id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build());
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(file.content(), headers, HttpStatus.OK);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('rse:write')")
    public ResponseEntity<RseIdeaResponse> create(
            @RequestParam(required = false) UUID locationId,
            @RequestParam String title,
            @RequestParam String description,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        byte[] bytes = (file != null && !file.isEmpty()) ? file.getBytes() : null;
        String fileName = (file != null && !file.isEmpty()) ? file.getOriginalFilename() : null;
        RseIdeaResponse created = service.create(
                currentUserProvider.getRequiredCurrentUser(), locationId, title, description, fileName, bytes);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('rse:write')")
    public RseIdeaResponse update(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID locationId,
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam long rowVersion,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        byte[] bytes = (file != null && !file.isEmpty()) ? file.getBytes() : null;
        String fileName = (file != null && !file.isEmpty()) ? file.getOriginalFilename() : null;
        return service.updateByAuthor(
                currentUserProvider.getRequiredCurrentUser(),
                id,
                locationId,
                title,
                description,
                rowVersion,
                fileName,
                bytes);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('rse:treat')")
    public RseIdeaResponse treat(@PathVariable UUID id, @Valid @RequestBody TreatRseIdeaRequest request) {
        return service.treat(currentUserProvider.getRequiredCurrentUser(), id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('rse:write', 'rse:treat')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(currentUserProvider.getRequiredCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }
}
