package com.cjlu.hotel.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Small helper that keeps monetary values at two decimal places.
 *
 * <p>Money is a {@code double} in this project because the figures are small and the
 * values are recalculated at most a few times per operation, but rounding is always
 * performed in one place so that two code paths can never disagree about the price of
 * the same stay.</p>
 */
public final class Money {

    private Money() {
        // utility class: no instances
    }

    /**
     * @param amount any amount
     * @return {@code amount} rounded to two decimal places, half up
     */
    public static double round(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * @param amount any amount
     * @return the amount formatted as plain currency, e.g. {@code 1234.50}
     */
    public static String format(double amount) {
        return String.format("%,.2f", round(amount));
    }
}
