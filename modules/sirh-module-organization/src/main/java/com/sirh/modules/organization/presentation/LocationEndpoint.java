package com.sirh.modules.organization.presentation;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.organization.application.dto.OrganizationDtos.CreateLocationRequest;
import com.sirh.modules.organization.application.dto.OrganizationDtos.LocationResponse;
import com.sirh.modules.organization.application.dto.OrganizationDtos.UpdateLocationRequest;
import com.sirh.modules.organization.application.service.LocationService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/locations")
public class LocationEndpoint {

    private final LocationService service;

    public LocationEndpoint(LocationService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('locations:read')")
    public PagedResult<LocationResponse> findAll(
            @RequestParam(required = false) Boolean published,
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(published, companyId, search, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('locations:read')")
    public LocationResponse findOne(@PathVariable UUID id) {
        return service.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('locations:write')")
    public ResponseEntity<LocationResponse> createLocation(@Valid @RequestBody CreateLocationRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('locations:write')")
    public LocationResponse updateLocation(@PathVariable UUID id, @Valid @RequestBody UpdateLocationRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('locations:write')")
    public ResponseEntity<Void> removeLocation(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
