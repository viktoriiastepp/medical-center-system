package com.medicalcenter.service;

import com.medicalcenter.exception.InvalidOperationException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money helpers. All amounts are BigDecimal with two decimals, rounded half-up. */
public final class Money {

    public static final BigDecimal ZERO = scale(BigDecimal.ZERO);

    private Money() {
    }

    public static BigDecimal scale(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal requirePositive(BigDecimal amount, String what) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidOperationException(what + " must be greater than zero");
        }
        return scale(amount);
    }

    public static String format(BigDecimal amount) {
        return amount == null ? "-" : "€" + scale(amount).toPlainString();
    }
}
