package com.sirh.modules.humanresources.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.CreateEmergencyContactRequest;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.EmergencyContactResponse;
import com.sirh.modules.humanresources.application.dto.HumanResourcesDtos.UpdateEmergencyContactRequest;
import com.sirh.modules.humanresources.application.ports.EmergencyContactRepository;
import com.sirh.modules.humanresources.application.ports.EmployeeRepository;
import com.sirh.modules.humanresources.domain.EmergencyContact;
import com.sirh.modules.humanresources.domain.HumanResourcesErrors;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class EmergencyContactService {

    private final EmergencyContactRepository emergencyContactRepository;
    private final EmployeeRepository employeeRepository;

    public EmergencyContactService(
            EmergencyContactRepository emergencyContactRepository, EmployeeRepository employeeRepository) {
        this.emergencyContactRepository = emergencyContactRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<EmergencyContactResponse> listByEmployee(UUID employeeId, CurrentUser currentUser) {
        ensureEmployeeExists(employeeId);
        enforceAccess(employeeId, currentUser, "emergency-contacts:read:all", "emergency-contacts:read:self");
        return emergencyContactRepository.findByEmployeeId(employeeId).stream()
                .map(EmergencyContactService::toResponse)
                .toList();
    }

    @Transactional
    public EmergencyContactResponse create(
            UUID employeeId, CreateEmergencyContactRequest request, CurrentUser currentUser) {
        ensureEmployeeExists(employeeId);
        enforceAccess(employeeId, currentUser, "emergency-contacts:write:all", "emergency-contacts:write:self");

        long existingCount = emergencyContactRepository.countByEmployeeId(employeeId);
        if (existingCount >= EmergencyContact.MAX_CONTACTS_PER_EMPLOYEE) {
            throw new DomainException(HumanResourcesErrors.maxEmergencyContactsReached());
        }

        EmergencyContact contact = EmergencyContact.create(
                employeeId,
                request.firstName(),
                request.lastName(),
                request.relationship(),
                request.phoneNumber(),
                request.secondaryPhone(),
                request.email());

        return toResponse(emergencyContactRepository.save(contact));
    }

    @Transactional
    public EmergencyContactResponse update(
            UUID contactId, UpdateEmergencyContactRequest request, CurrentUser currentUser) {
        EmergencyContact contact = emergencyContactRepository
                .findById(contactId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.emergencyContactNotFound(contactId)));

        enforceAccess(
                contact.getEmployeeId(), currentUser, "emergency-contacts:write:all", "emergency-contacts:write:self");

        if (!contact.getRowVersion().equals(request.rowVersion())) {
            throw new DomainException(HumanResourcesErrors.concurrencyConflict("emergency contact"));
        }

        contact.update(
                request.firstName(),
                request.lastName(),
                request.relationship(),
                request.phoneNumber(),
                request.secondaryPhone(),
                request.email());

        return toResponse(emergencyContactRepository.save(contact));
    }

    @Transactional
    public void delete(UUID contactId, CurrentUser currentUser) {
        EmergencyContact contact = emergencyContactRepository
                .findById(contactId)
                .orElseThrow(() -> new DomainException(HumanResourcesErrors.emergencyContactNotFound(contactId)));

        enforceAccess(
                contact.getEmployeeId(), currentUser, "emergency-contacts:write:all", "emergency-contacts:write:self");

        emergencyContactRepository.deleteById(contactId);
    }

    private void ensureEmployeeExists(UUID employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new DomainException(HumanResourcesErrors.employeeNotFound(employeeId));
        }
    }

    private static void enforceAccess(
            UUID targetEmployeeId, CurrentUser currentUser, String allPermission, String selfPermission) {
        if (currentUser.hasPermission(allPermission)) {
            return;
        }
        boolean isSelf =
                currentUser.employeeId() != null && currentUser.employeeId().equals(targetEmployeeId);
        if (isSelf && currentUser.hasPermission(selfPermission)) {
            return;
        }
        throw new DomainException(HumanResourcesErrors.accessDenied());
    }

    private static EmergencyContactResponse toResponse(EmergencyContact contact) {
        return new EmergencyContactResponse(
                contact.getId(),
                contact.getEmployeeId(),
                contact.getFirstName(),
                contact.getLastName(),
                contact.getRelationship(),
                contact.getPhoneNumber(),
                contact.getSecondaryPhone(),
                contact.getEmail(),
                contact.getRowVersion());
    }
}
