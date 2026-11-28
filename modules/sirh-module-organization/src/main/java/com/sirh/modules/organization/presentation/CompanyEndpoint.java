package com.sirh.modules.organization.presentation;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CompanyResponse;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateCompanyRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateCompanyRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateCompanyStatusRequest;
import com.sirh.modules.organization.application.service.CompanyService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyEndpoint {

    private final CompanyService service;

    public CompanyEndpoint(CompanyService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('companies:read')")
    public PagedResult<CompanyResponse> findAll(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(active, search, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('companies:read')")
    public CompanyResponse findOne(@PathVariable UUID id) {
        return service.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('companies:write')")
    public ResponseEntity<CompanyResponse> createCompany(@Valid @RequestBody CreateCompanyRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('companies:write')")
    public CompanyResponse updateCompany(@PathVariable UUID id, @Valid @RequestBody UpdateCompanyRequest body) {
        return service.update(id, body);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('companies:write')")
    public CompanyResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody UpdateCompanyStatusRequest body) {
        return service.updateStatus(id, body);
    }
}
