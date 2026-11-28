package com.sirh.modules.internallife.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.ArchiveCommonDocumentRequest;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.CommonDocumentResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.DownloadedInternalFile;
import com.sirh.modules.internallife.application.service.CommonDocumentService;
import com.sirh.modules.internallife.domain.CommonDocumentCategory;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@RequestMapping("/api/v1/common-documents")
@Tag(name = "Common Documents & Welcome Kits", description = "Company intranet documents, welcome kits, and CSE publications")
public class CommonDocumentEndpoint {

    private final CommonDocumentService service;
    private final CurrentUserProvider currentUserProvider;

    public CommonDocumentEndpoint(CommonDocumentService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('common-docs:read', 'welcome-kits:read')")
    public PagedResult<CommonDocumentResponse> list(
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) CommonDocumentCategory category,
            @RequestParam(required = false) Boolean isWelcomeKit,
            @RequestParam(required = false) UUID contractTypeId,
            @RequestParam(required = false) Boolean archived,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(
                companyId,
                category,
                isWelcomeKit,
                contractTypeId,
                archived,
                search,
                PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('common-docs:read', 'welcome-kits:read')")
    public CommonDocumentResponse getById(@PathVariable UUID id) {
        return service.getById(id);
    }

    @GetMapping("/{id}/file")
    @PreAuthorize("hasAnyAuthority('common-docs:read', 'welcome-kits:read')")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        DownloadedInternalFile file = service.download(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build());
        headers.set("X-Content-Type-Options", "nosniff");
        return new ResponseEntity<>(file.content(), headers, HttpStatus.OK);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('common-docs:write', 'common-docs:write:cse', 'welcome-kits:write')")
    public ResponseEntity<CommonDocumentResponse> create(
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) UUID contractTypeId,
            @RequestParam CommonDocumentCategory category,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "false") boolean isWelcomeKit,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        byte[] bytes = file != null ? file.getBytes() : null;
        String fileName = file != null ? file.getOriginalFilename() : null;
        CommonDocumentResponse created = service.create(
                currentUserProvider.getRequiredCurrentUser(),
                companyId,
                contractTypeId,
                category,
                title,
                description,
                isWelcomeKit,
                fileName,
                bytes);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('common-docs:write', 'common-docs:write:cse', 'welcome-kits:write')")
    public CommonDocumentResponse update(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) UUID contractTypeId,
            @RequestParam CommonDocumentCategory category,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "false") boolean isWelcomeKit,
            @RequestParam long rowVersion,
            @RequestPart(value = "file", required = false) MultipartFile file)
            throws IOException {
        byte[] bytes = (file != null && !file.isEmpty()) ? file.getBytes() : null;
        String fileName = (file != null && !file.isEmpty()) ? file.getOriginalFilename() : null;
        return service.update(
                currentUserProvider.getRequiredCurrentUser(),
                id,
                companyId,
                contractTypeId,
                category,
                title,
                description,
                isWelcomeKit,
                rowVersion,
                fileName,
                bytes);
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyAuthority('common-docs:write', 'common-docs:write:cse', 'welcome-kits:write')")
    public ResponseEntity<Void> archive(@PathVariable UUID id, @RequestBody ArchiveCommonDocumentRequest request) {
        service.setArchived(currentUserProvider.getRequiredCurrentUser(), id, request.archived());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('common-docs:write', 'common-docs:write:cse', 'welcome-kits:write')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(currentUserProvider.getRequiredCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }
}
