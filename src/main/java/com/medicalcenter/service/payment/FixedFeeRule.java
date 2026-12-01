package com.medicalcenter.service.payment;

import com.medicalcenter.exception.InvalidPaymentRuleException;
import com.medicalcenter.service.Money;
import java.math.BigDecimal;

/** Pays a fixed fee per eligible case, never more than the case earned. */
public class FixedFeeRule implements PaymentRule {

    private final BigDecimal fee;

    public FixedFeeRule(BigDecimal fee) {
        if (fee == null || fee.signum() < 0) {
            throw new InvalidPaymentRuleException("A fixed fee cannot be negative, got " + fee);
        }
        this.fee = Money.scale(fee);
    }

    @Override
    public BigDecimal calculate(BigDecimal eligibleAmount) {
        return Money.scale(fee.min(eligibleAmount));
    }

    @Override
    public String describe() {
        return "Fixed fee of " + Money.format(fee) + " per case";
    }
}
