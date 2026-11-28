package com.sirh.modules.health.domain;

import com.sirh.buildingblocks.domain.DomainError;

public final class HealthErrors {

    private HealthErrors() {}

    public static DomainError medicalVisitNotFound() {
        return DomainError.notFound("health.medical_visit_not_found", "Medical visit not found");
    }

    public static DomainError medicalVisitForbidden() {
        return DomainError.forbidden(
                "health.medical_visit_forbidden",
                "Medical secrecy restricts access to the employee or authorized HR personnel");
    }

    public static DomainError convocationRequired() {
        return DomainError.validation(
                "health.convocation_required", "A convocation file is mandatory to schedule a medical visit");
    }

    public static DomainError reportNotFound() {
        return DomainError.notFound("health.report_not_found", "No medical report is attached to this visit");
    }

    public static DomainError employeeNotFound() {
        return DomainError.notFound("health.employee_not_found", "Target employee does not exist");
    }

    public static DomainError versionConflict() {
        return DomainError.conflict(
                "health.version_conflict", "The medical visit was modified concurrently; reload and retry");
    }

    public static DomainError notificationNotFound() {
        return DomainError.notFound("health.notification_not_found", "Notification not found");
    }

    public static DomainError notificationForbidden() {
        return DomainError.forbidden(
                "health.notification_forbidden", "You can only access or modify your own notifications");
    }
}
