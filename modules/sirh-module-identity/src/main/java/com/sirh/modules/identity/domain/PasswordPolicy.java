package com.sirh.modules.identity.domain;

import com.sirh.buildingblocks.domain.DomainError;
import java.util.Optional;

/**
 * Enforces password complexity rules (US-007 / US-008):
 * Minimum 10 characters, at least one uppercase letter, one lowercase letter, one digit, and one symbol.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 128;

    private PasswordPolicy() {}

    public static Optional<DomainError> validate(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_LENGTH || rawPassword.length() > MAX_LENGTH) {
            return Optional.of(DomainError.validation(
                    "password.length",
                    "Password must be between " + MIN_LENGTH + " and " + MAX_LENGTH + " characters long."));
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;

        for (int i = 0; i < rawPassword.length(); i++) {
            char c = rawPassword.charAt(i);
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isWhitespace(c)) {
                hasSymbol = true;
            }
        }

        if (!hasUpper || !hasLower || !hasDigit || !hasSymbol) {
            return Optional.of(
                    DomainError.validation(
                            "password.complexity",
                            "Password must include at least one uppercase letter, one lowercase letter, one digit, and one special character."));
        }
        return Optional.empty();
    }
}
