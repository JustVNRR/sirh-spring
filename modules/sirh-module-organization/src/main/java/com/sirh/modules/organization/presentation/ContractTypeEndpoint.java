package com.sirh.modules.organization.presentation;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.application.dto.OrganizationDtos.ContractTypeResponse;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateContractTypeRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateContractTypeRequest;
import com.sirh.modules.organization.application.service.ContractTypeService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/contract-types")
public class ContractTypeEndpoint {

    private final ContractTypeService service;

    public ContractTypeEndpoint(ContractTypeService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('contract-types:read')")
    public PagedResult<ContractTypeResponse> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(search, active, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('contract-types:read')")
    public ContractTypeResponse findOne(@PathVariable UUID id) {
        return service.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('contract-types:write')")
    public ResponseEntity<ContractTypeResponse> createType(@Valid @RequestBody CreateContractTypeRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('contract-types:write')")
    public ContractTypeResponse updateType(
            @PathVariable UUID id, @Valid @RequestBody UpdateContractTypeRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('contract-types:write')")
    public ResponseEntity<Void> removeType(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
