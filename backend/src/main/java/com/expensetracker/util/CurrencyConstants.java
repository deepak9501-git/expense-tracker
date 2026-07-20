package com.expensetracker.util;

/** App-wide currency display (INR). */
public final class CurrencyConstants {

    public static final String SYMBOL = "₹";

    private CurrencyConstants() {
    }

    public static String format(java.math.BigDecimal amount) {
        if (amount == null) {
            return SYMBOL + "0.00";
        }
        return SYMBOL + amount.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
