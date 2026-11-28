package com.sirh.buildingblocks.domain;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public record DomainError(
        String code, String message, ErrorType type, Map<String, Object> details) {

    public DomainError {
        Objects.requireNonNull(code, "Error code must not be null");
        Objects.requireNonNull(message, "Error message must not be null");
        Objects.requireNonNull(type, "Error type must not be null");
        details = details == null ? Map.of() : Collections.unmodifiableMap(Map.copyOf(details));
    }

    public static DomainError validation(String code, String message) {
        return new DomainError(code, message, ErrorType.VALIDATION, Map.of());
    }

    public static DomainError validation(String code, String message, Map<String, Object> details) {
        return new DomainError(code, message, ErrorType.VALIDATION, details);
    }

    public static DomainError unauthorized(String code, String message) {
        return new DomainError(code, message, ErrorType.UNAUTHORIZED, Map.of());
    }

    public static DomainError forbidden(String code, String message) {
        return new DomainError(code, message, ErrorType.FORBIDDEN, Map.of());
    }

    public static DomainError notFound(String code, String message) {
        return new DomainError(code, message, ErrorType.NOT_FOUND, Map.of());
    }

    public static DomainError conflict(String code, String message) {
        return new DomainError(code, message, ErrorType.CONFLICT, Map.of());
    }

    public static DomainError unprocessable(String code, String message) {
        return new DomainError(code, message, ErrorType.UNPROCESSABLE_ENTITY, Map.of());
    }

    public static DomainError locked(String code, String message) {
        return new DomainError(code, message, ErrorType.LOCKED, Map.of());
    }

    public static DomainError tooManyRequests(String code, String message) {
        return new DomainError(code, message, ErrorType.TOO_MANY_REQUESTS, Map.of());
    }
}
