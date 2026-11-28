package com.sirh.modules.internallife.presentation;

import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.CreateStaffRepresentativeRequest;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.StaffRepresentativeResponse;
import com.sirh.modules.internallife.application.dto.InternalLifeDtos.UpdateStaffRepresentativeRequest;
import com.sirh.modules.internallife.application.service.StaffRepresentativeService;
import com.sirh.modules.internallife.domain.StaffRepresentativeRole;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/staff-representatives")
@Tag(name = "Staff Representatives (CSE)", description = "Directory of CSE representatives and harassment advisors")
public class StaffRepresentativeEndpoint {

    private final StaffRepresentativeService service;

    public StaffRepresentativeEndpoint(StaffRepresentativeService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('staff-reps:read')")
    public PagedResult<StaffRepresentativeResponse> list(
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) StaffRepresentativeRole role,
            @RequestParam(required = false) Boolean harassmentAdvisor,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(companyId, role, harassmentAdvisor, search, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('staff-reps:read')")
    public StaffRepresentativeResponse getById(@PathVariable UUID id) {
        return service.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('staff-reps:write')")
    public ResponseEntity<StaffRepresentativeResponse> create(
            @Valid @RequestBody CreateStaffRepresentativeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('staff-reps:write')")
    public StaffRepresentativeResponse update(
            @PathVariable UUID id, @Valid @RequestBody UpdateStaffRepresentativeRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('staff-reps:write')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
