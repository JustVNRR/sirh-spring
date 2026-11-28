package com.sirh.modules.humanresources.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreateEmergencyContactRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmergencyContactResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.UpdateEmergencyContactRequest;
import com.sirh.modules.humanresources.application.service.EmergencyContactService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class EmergencyContactEndpoint {

    private final EmergencyContactService service;
    private final CurrentUserProvider currentUserProvider;

    public EmergencyContactEndpoint(EmergencyContactService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/employees/{employeeId}/emergency-contacts")
    @PreAuthorize("hasAnyAuthority('emergency-contacts:read:all','emergency-contacts:read:self')")
    public List<EmergencyContactResponse> listContacts(@PathVariable UUID employeeId) {
        return service.listByEmployee(employeeId, currentUserProvider.requireCurrentUser());
    }

    @PostMapping("/employees/{employeeId}/emergency-contacts")
    @PreAuthorize("hasAnyAuthority('emergency-contacts:write:all','emergency-contacts:write:self')")
    public ResponseEntity<EmergencyContactResponse> addContact(
            @PathVariable UUID employeeId, @Valid @RequestBody CreateEmergencyContactRequest body) {
        EmergencyContactResponse created = service.create(employeeId, body, currentUserProvider.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/emergency-contacts/{id}")
    @PreAuthorize("hasAnyAuthority('emergency-contacts:write:all','emergency-contacts:write:self')")
    public EmergencyContactResponse updateContact(
            @PathVariable UUID id, @Valid @RequestBody UpdateEmergencyContactRequest body) {
        return service.update(id, body, currentUserProvider.requireCurrentUser());
    }

    @DeleteMapping("/emergency-contacts/{id}")
    @PreAuthorize("hasAnyAuthority('emergency-contacts:write:all','emergency-contacts:write:self')")
    public ResponseEntity<Void> removeContact(@PathVariable UUID id) {
        service.delete(id, currentUserProvider.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }
}
