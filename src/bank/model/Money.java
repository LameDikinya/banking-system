package bank.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Small helper so every currency value is handled to 2 decimal places (BWP). */
public final class Money {
    private Money() { }

    public static BigDecimal of(String value) {
        return round(new BigDecimal(value));
    }

    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
