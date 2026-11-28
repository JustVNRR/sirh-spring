package com.sirh.buildingblocks.domain;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;

public final class Result<T> {

    private final T value;
    private final DomainError error;
    private final boolean success;

    private Result(T value, DomainError error, boolean success) {
        this.value = value;
        this.error = error;
        this.success = success;
    }

    public static <T> Result<T> success(T value) {
        return new Result<>(value, null, true);
    }

    public static Result<Void> ok() {
        return new Result<>(null, null, true);
    }

    public static <T> Result<T> failure(DomainError error) {
        Objects.requireNonNull(error, "Failure result requires a non-null DomainError");
        return new Result<>(null, error, false);
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isFailure() {
        return !success;
    }

    public T getValue() {
        if (!success) {
            throw new NoSuchElementException("Cannot access value of a failed Result: " + error.code());
        }
        return value;
    }

    public DomainError getError() {
        if (success) {
            throw new NoSuchElementException("Cannot access error of a successful Result");
        }
        return error;
    }

    public <R> Result<R> map(Function<T, R> mapper) {
        if (isFailure()) {
            return Result.failure(error);
        }
        return Result.success(mapper.apply(value));
    }
}
