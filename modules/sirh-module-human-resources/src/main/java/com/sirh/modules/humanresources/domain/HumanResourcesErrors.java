package com.sirh.modules.humanresources.domain;

import com.sirh.buildingblocks.domain.DomainError;
import java.util.UUID;

public final class HumanResourcesErrors {

    private HumanResourcesErrors() {}

    public static DomainError employeeNotFound(UUID id) {
        return DomainError.notFound("HR_EMPLOYEE_NOT_FOUND", "Employee not found: " + id);
    }

    public static DomainError companyNotFound(UUID id) {
        return DomainError.notFound("HR_COMPANY_NOT_FOUND", "Company not found: " + id);
    }

    public static DomainError locationNotFound(UUID id) {
        return DomainError.notFound("HR_LOCATION_NOT_FOUND", "Location not found: " + id);
    }

    public static DomainError locationCompanyMismatch() {
        return DomainError.validation(
                "HR_LOCATION_COMPANY_MISMATCH", "Location does not belong to the specified company.");
    }

    public static DomainError contractTypeNotFound(UUID id) {
        return DomainError.notFound("HR_CONTRACT_TYPE_NOT_FOUND", "Contract type not found: " + id);
    }

    public static DomainError managerNotFound(UUID id) {
        return DomainError.notFound("HR_MANAGER_NOT_FOUND", "Manager employee not found: " + id);
    }

    public static DomainError selfManagerNotAllowed() {
        return DomainError.validation(
                "HR_SELF_MANAGER_NOT_ALLOWED", "An employee cannot be their own direct manager.");
    }

    public static DomainError invalidPositionDates() {
        return DomainError.validation(
                "HR_INVALID_POSITION_DATES", "Position end date cannot be earlier than start date.");
    }

    public static DomainError emergencyContactNotFound(UUID id) {
        return DomainError.notFound("HR_EMERGENCY_CONTACT_NOT_FOUND", "Emergency contact not found: " + id);
    }

    public static DomainError maxEmergencyContactsReached() {
        return DomainError.unprocessable(
                "HR_MAX_EMERGENCY_CONTACTS_REACHED",
                "An employee cannot have more than "
                        + EmergencyContact.MAX_CONTACTS_PER_EMPLOYEE
                        + " emergency contacts.");
    }

    public static DomainError positionNotFound(UUID id) {
        return DomainError.notFound("HR_POSITION_NOT_FOUND", "Position not found: " + id);
    }

    public static DomainError positionReferenced(UUID id) {
        return DomainError.conflict(
                "HR_POSITION_REFERENCED",
                "Position " + id + " is referenced by an employment contract or job sheet and cannot be deleted.");
    }

    public static DomainError accessDenied() {
        return DomainError.forbidden("HR_ACCESS_DENIED", "You are not authorized to access this HR resource.");
    }

    public static DomainError concurrencyConflict(String resource) {
        return DomainError.conflict(
                "HR_CONCURRENCY_CONFLICT",
                "The " + resource + " was modified by another user. Please refresh and retry.");
    }

    public static DomainError documentNotFound(UUID id) {
        return DomainError.notFound("HR_DOCUMENT_NOT_FOUND", "Employee document not found: " + id);
    }

    public static DomainError invalidDocumentPayload(String message) {
        return DomainError.validation("HR_DOCUMENT_VALIDATION_ERROR", message);
    }
}
