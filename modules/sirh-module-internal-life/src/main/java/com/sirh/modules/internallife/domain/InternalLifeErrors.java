package com.sirh.modules.internallife.domain;

import com.sirh.buildingblocks.domain.DomainError;

public final class InternalLifeErrors {

    private InternalLifeErrors() {}

    public static DomainError commonDocumentNotFound() {
        return DomainError.notFound("internal_life.common_document_not_found", "Common document not found");
    }

    public static DomainError commonDocumentForbidden() {
        return DomainError.forbidden(
                "internal_life.common_document_forbidden",
                "Insufficient permission to modify documents in this category");
    }

    public static DomainError fileRequired() {
        return DomainError.validation("internal_life.file_required", "A document file is mandatory");
    }

    public static DomainError companyNotFound() {
        return DomainError.notFound("internal_life.company_not_found", "Referenced company does not exist");
    }

    public static DomainError locationNotFound() {
        return DomainError.notFound("internal_life.location_not_found", "Referenced location does not exist");
    }

    public static DomainError contractTypeNotFound() {
        return DomainError.notFound("internal_life.contract_type_not_found", "Referenced contract type does not exist");
    }

    public static DomainError employeeNotFound() {
        return DomainError.notFound("internal_life.employee_not_found", "Referenced employee does not exist");
    }

    public static DomainError staffRepresentativeNotFound() {
        return DomainError.notFound("internal_life.staff_rep_not_found", "Staff representative not found");
    }

    public static DomainError staffRepresentativeDuplicateEmail() {
        return DomainError.conflict(
                "internal_life.staff_rep_duplicate_email",
                "A staff representative with this email already exists for this company");
    }

    public static DomainError invalidMandateDates() {
        return DomainError.validation(
                "internal_life.invalid_mandate_dates", "Mandate end date must be on or after start date");
    }

    public static DomainError rseIdeaNotFound() {
        return DomainError.notFound("internal_life.rse_idea_not_found", "RSE idea not found");
    }

    public static DomainError rseIdeaForbidden() {
        return DomainError.forbidden(
                "internal_life.rse_idea_forbidden", "You are not authorized to access or modify this RSE idea");
    }

    public static DomainError rseIdeaLocked() {
        return DomainError.conflict(
                "internal_life.rse_idea_locked", "An RSE idea can only be edited by its author while SUBMITTED");
    }

    public static DomainError rseAttachmentNotFound() {
        return DomainError.notFound("internal_life.rse_attachment_not_found", "No attachment is linked to this idea");
    }

    public static DomainError invalidRseStatusTransition() {
        return DomainError.validation(
                "internal_life.invalid_rse_status", "Target status must be IN_REVIEW, TREATED, or REJECTED");
    }

    public static DomainError versionConflict() {
        return DomainError.conflict(
                "internal_life.version_conflict", "The resource was modified concurrently; reload and retry");
    }

    public static DomainError quizNotFound() {
        return DomainError.notFound("internal_life.quiz_not_found", "Onboarding quiz not found");
    }

    public static DomainError quizNotPublished() {
        return DomainError.validation(
                "internal_life.quiz_not_published", "Cannot start an attempt on an unpublished quiz");
    }

    public static DomainError quizPublishValidationFailed(String detail) {
        return DomainError.validation("internal_life.quiz_publish_invalid", detail);
    }

    public static DomainError invalidPassingScore() {
        return DomainError.validation(
                "internal_life.invalid_passing_score", "Passing score percent must be between 0 and 100");
    }

    public static DomainError attemptNotFound() {
        return DomainError.notFound("internal_life.attempt_not_found", "Quiz attempt not found");
    }

    public static DomainError attemptForbidden() {
        return DomainError.forbidden(
                "internal_life.attempt_forbidden", "You can only submit your own quiz attempt");
    }

    public static DomainError attemptAlreadySubmitted() {
        return DomainError.conflict(
                "internal_life.attempt_already_submitted", "This quiz attempt has already been submitted");
    }

    public static DomainError invalidAttemptSubmission(String detail) {
        return DomainError.validation("internal_life.invalid_attempt_submission", detail);
    }
}
