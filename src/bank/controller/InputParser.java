package bank.controller;

import java.math.BigDecimal;

/** Turns text typed by the user into values, with friendly error messages. */
final class InputParser {
    private InputParser() { }

    /** Parses a money amount such as "250" or "250.50". Throws IllegalArgumentException with a clear message. */
    static BigDecimal amount(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Enter an amount.");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid amount, for example 250.00.");
        }
        if (value.scale() > 2) {
            throw new IllegalArgumentException("Amounts can have at most 2 decimal places.");
        }
        return value;
    }

    static boolean blank(String text) {
        return text == null || text.isBlank();
    }
}
