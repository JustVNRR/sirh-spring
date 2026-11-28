package com.sirh.modules.humanresources.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreatePositionRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.PositionResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.UpdatePositionRequest;
import com.sirh.modules.humanresources.application.service.PositionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PositionEndpoint {

    private final PositionService service;
    private final CurrentUserProvider currentUserProvider;

    public PositionEndpoint(PositionService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/employees/{employeeId}/positions")
    @PreAuthorize("hasAnyAuthority('positions:read:all','positions:read:team','positions:read:self')")
    public List<PositionResponse> listEmployeePositions(@PathVariable UUID employeeId) {
        return service.listByEmployee(employeeId, currentUserProvider.requireCurrentUser());
    }

    @PostMapping("/positions")
    @PreAuthorize("hasAuthority('positions:write')")
    public ResponseEntity<PositionResponse> createPosition(@Valid @RequestBody CreatePositionRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body));
    }

    @PutMapping("/positions/{id}")
    @PreAuthorize("hasAuthority('positions:write')")
    public PositionResponse updatePosition(@PathVariable UUID id, @Valid @RequestBody UpdatePositionRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/positions/{id}")
    @PreAuthorize("hasAuthority('positions:write')")
    public ResponseEntity<Void> deletePosition(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
