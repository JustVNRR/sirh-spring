package com.sirh.buildingblocks.domain;

/**
 * Validates French 14-digit SIRET numbers using the standard Luhn checksum
 * (with official La Poste SIREN 356000000 exception handled cleanly).
 */
public final class SiretValidator {

    private SiretValidator() {}

    public static boolean isValid(String rawSiret) {
        if (rawSiret == null) {
            return false;
        }
        String digits = rawSiret.replaceAll("\\s+", "");
        if (digits.length() != 14) {
            return false;
        }
        for (int i = 0; i < 14; i++) {
            if (!Character.isDigit(digits.charAt(i))) {
                return false;
            }
        }
        // Official French INSEE rule for La Poste (SIREN 356000000): sum of digits divisible by 5
        if (digits.startsWith("356000000")) {
            int digitSum = 0;
            for (int i = 0; i < 14; i++) {
                digitSum += digits.charAt(i) - '0';
            }
            return digitSum % 5 == 0;
        }
        int sum = 0;
        for (int i = 0; i < 14; i++) {
            int digit = digits.charAt(i) - '0';
            if (i % 2 == 0) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
        }
        return sum % 10 == 0;
    }
}
