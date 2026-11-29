package com.sirh.modules.contracts.domain;

import com.sirh.buildingblocks.domain.DomainError;
import java.util.UUID;

public final class ContractsErrors {

    private ContractsErrors() {}

    public static DomainError modelNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_MODEL_NOT_FOUND", "Contract model not found: " + id);
    }

    public static DomainError contractNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_CONTRACT_NOT_FOUND", "Employment contract not found: " + id);
    }

    public static DomainError contractNotFoundForPosition(UUID positionId) {
        return DomainError.notFound(
                "CONTRACTS_CONTRACT_FOR_POSITION_NOT_FOUND",
                "No employment contract attached to position: " + positionId);
    }

    public static DomainError contractAlreadyExistsForPosition(UUID positionId) {
        return DomainError.conflict(
                "CONTRACTS_POSITION_ALREADY_HAS_CONTRACT",
                "An employment contract already exists for position: " + positionId);
    }

    public static DomainError jobSheetNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_JOB_SHEET_NOT_FOUND", "Job sheet not found: " + id);
    }

    public static DomainError jobSheetNotFoundForPosition(UUID positionId) {
        return DomainError.notFound(
                "CONTRACTS_JOB_SHEET_FOR_POSITION_NOT_FOUND", "No job sheet attached to position: " + positionId);
    }

    public static DomainError jobSheetAlreadyExistsForPosition(UUID positionId) {
        return DomainError.conflict(
                "CONTRACTS_POSITION_ALREADY_HAS_JOB_SHEET", "A job sheet already exists for position: " + positionId);
    }

    public static DomainError companyNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_COMPANY_NOT_FOUND", "Company not found: " + id);
    }

    public static DomainError contractTypeNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_CONTRACT_TYPE_NOT_FOUND", "Contract type not found: " + id);
    }

    public static DomainError positionNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_POSITION_NOT_FOUND", "Position not found: " + id);
    }

    public static DomainError employeeNotFound(UUID id) {
        return DomainError.notFound("CONTRACTS_EMPLOYEE_NOT_FOUND", "Employee not found: " + id);
    }

    public static DomainError invalidTemplateSyntax(String detail) {
        return DomainError.validation(
                "CONTRACTS_INVALID_TEMPLATE_SYNTAX", "Invalid contract template syntax: " + detail);
    }

    public static DomainError validationError(String message) {
        return DomainError.validation("CONTRACTS_VALIDATION_ERROR", message);
    }

    public static DomainError accessDenied() {
        return DomainError.forbidden(
                "CONTRACTS_ACCESS_DENIED", "You are not authorized to access this contract resource.");
    }

    public static DomainError concurrencyConflict(String resource) {
        return DomainError.conflict(
                "CONTRACTS_CONCURRENCY_CONFLICT",
                "The " + resource + " was modified by another user. Please refresh and retry.");
    }
}
