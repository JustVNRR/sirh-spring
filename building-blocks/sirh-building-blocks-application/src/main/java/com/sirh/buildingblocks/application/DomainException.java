package com.sirh.buildingblocks.application;

import com.sirh.buildingblocks.domain.DomainError;
import java.util.Objects;

public final class DomainException extends RuntimeException {

    private final DomainError error;

    public DomainException(DomainError error) {
        super(Objects.requireNonNull(error, "DomainError must not be null").message());
        this.error = error;
    }

    public DomainError getError() {
        return error;
    }
}
