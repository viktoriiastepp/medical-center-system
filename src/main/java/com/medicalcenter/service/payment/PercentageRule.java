package com.medicalcenter.service.payment;

import com.medicalcenter.exception.InvalidPaymentRuleException;
import com.medicalcenter.service.Money;
import java.math.BigDecimal;

/** Pays a percentage of the eligible amount, for example 60% of €180 = €108. */
public class PercentageRule implements PaymentRule {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BigDecimal percent;

    public PercentageRule(BigDecimal percent) {
        if (percent == null || percent.signum() < 0 || percent.compareTo(HUNDRED) > 0) {
            throw new InvalidPaymentRuleException("A percentage rate must be between 0 and 100, got " + percent);
        }
        this.percent = percent;
    }

    public PercentageRule(int percent) {
        this(BigDecimal.valueOf(percent));
    }

    @Override
    public BigDecimal calculate(BigDecimal eligibleAmount) {
        return Money.scale(eligibleAmount.multiply(percent).divide(HUNDRED));
    }

    @Override
    public String describe() {
        return percent.stripTrailingZeros().toPlainString() + "% of actual cost";
    }

    public BigDecimal getPercent() {
        return percent;
    }
}
