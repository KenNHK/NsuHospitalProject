package storage;

import java.math.BigDecimal;
import java.util.Objects;

public final class Checks {
    private Checks() {}

    public static String text(String value, String field) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(field + " is required");
        return value.strip();
    }

    public static BigDecimal money(BigDecimal value) {
        if (Objects.requireNonNull(value).signum() < 0)
            throw new IllegalArgumentException("Negative amount");
        try {
            return value.setScale(2);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use at most two decimal places", e);
        }
    }

    public static int positive(int value) {
        if (value <= 0) throw new IllegalArgumentException("Expected a positive number");
        return value;
    }
}
