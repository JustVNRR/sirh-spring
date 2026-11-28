package com.sirh.modules.humanresources.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreateEmployeeRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmployeeDetailResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmployeeListItemResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.UpdateEmployeeRequest;
import com.sirh.modules.humanresources.application.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeEndpoint {

    private final EmployeeService service;
    private final CurrentUserProvider currentUserProvider;

    public EmployeeEndpoint(EmployeeService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('employees:read:all','employees:read:team')")
    public PagedResult<EmployeeListItemResponse> listEmployees(
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) String job,
            @RequestParam(required = false) UUID managerId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean inPosition,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        return service.list(
                companyId,
                job,
                managerId,
                department,
                active,
                inPosition,
                role,
                search,
                PagedRequest.of(page, pageSize),
                currentUserProvider.requireCurrentUser());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('employees:read:all','employees:read:team','employees:read:self')")
    public EmployeeDetailResponse getEmployee(@PathVariable UUID id) {
        return service.getById(id, currentUserProvider.requireCurrentUser());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('employees:write')")
    public ResponseEntity<EmployeeDetailResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest body) {
        EmployeeDetailResponse created = service.create(body, currentUserProvider.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('employees:write')")
    public EmployeeDetailResponse updateEmployee(
            @PathVariable UUID id, @Valid @RequestBody UpdateEmployeeRequest body) {
        return service.update(id, body, currentUserProvider.requireCurrentUser());
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('employees:write')")
    public ResponseEntity<Void> deactivateEmployee(@PathVariable UUID id) {
        service.deactivate(id, currentUserProvider.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('employees:write')")
    public ResponseEntity<Void> activateEmployee(@PathVariable UUID id) {
        service.activate(id, currentUserProvider.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }
}
