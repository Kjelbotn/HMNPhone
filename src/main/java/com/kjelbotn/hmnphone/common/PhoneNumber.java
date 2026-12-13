package com.kjelbotn.hmnphone.common;

import java.util.Objects;

/**
 * A Minecraft phone number.
 *
 * The number is kept as a string so leading zeroes are never lost. The
 * canonical display format is 3-2-3 digits, for example "461 25 167".
 */
public record PhoneNumber(String digits) {
    public PhoneNumber {
        Objects.requireNonNull(digits, "Phone number cannot be null");
        if (!digits.matches("\\d{8}")) {
            throw new IllegalArgumentException("A phone number must contain exactly eight digits.");
        }
    }

    public static PhoneNumber parse(String input) {
        Objects.requireNonNull(input, "Phone number cannot be null");
        String normalized = input.replaceAll("[\\s-]", "");
        return new PhoneNumber(normalized);
    }

    public String formatted() {
        return digits.substring(0, 3) + " "
                + digits.substring(3, 5) + " "
                + digits.substring(5, 8);
    }

    @Override
    public String toString() {
        return formatted();
    }
}
