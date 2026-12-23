package storage;

import java.util.Locale;

/*
 * Shared input validation and money formatting helpers.
 * All methods are static and the constructor is private because this
 * class only checks values (no objects of Checks are ever created).
 * Money values are checked for negatives, huge values, and rounded
 * to exactly 2 decimal places for consistent BDT billing.
 */
public final class Checks {

    public static final double MAX_MONEY = 1_000_000_000.0;

    private Checks() {}


    // Non-blank text trim check
    public static String text(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }

        return value.strip();
    }


    // Money amount validation and 2-decimal rounding
    public static double money(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            throw new IllegalArgumentException("Negative or invalid amount");
        }

        if (value > MAX_MONEY) {
            throw new IllegalArgumentException("Amount is too large");
        }

        return Math.round(value * 100.0) / 100.0;
    }


    // Positive whole number check
    public static int positive(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Expected a positive number");
        }

        return value;
    }


    // Money text parser
    public static String amountText(String input) {
        String value = text(input, "Amount");
        int dots = 0;
        int digits = 0;
        int dotIndex = -1;

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '.') {
                dots++;
                dotIndex = i;
            } else if (c >= '0' && c <= '9') {
                digits++;
            } else {
                throw new IllegalArgumentException("Enter a nonnegative amount such as 250.50");
            }
        }

        if (dots > 1 || digits == 0) {
            throw new IllegalArgumentException("Enter an amount such as 250.50");
        }

        if (dotIndex >= 0 && value.length() - dotIndex - 1 > 2) {
            throw new IllegalArgumentException("Use at most two decimal places");
        }

        return value;
    }


    public static double parseMoney(String input) {
        String cleaned = amountText(input);
        double parsed;

        try {
            parsed = Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid amount such as 250.50", e);
        }

        return money(parsed);
    }


    // Two-decimal money formatter
    public static String formatMoney(double value) {
        return String.format(Locale.US, "%.2f", money(value));
    }
}
