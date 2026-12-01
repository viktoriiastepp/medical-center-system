package com.medicalcenter.service.payment;

import com.medicalcenter.exception.InvalidPaymentRuleException;
import com.medicalcenter.model.PaymentRuleType;
import java.math.BigDecimal;

/** Builds the right PaymentRule from its stored type and value. */
public final class PaymentRules {

    private PaymentRules() {
    }

    public static PaymentRule of(PaymentRuleType type, BigDecimal value) {
        if (type == null) {
            throw new InvalidPaymentRuleException("A payment rule type is required");
        }
        return switch (type) {
            case PERCENTAGE -> new PercentageRule(value);
            case FIXED_FEE -> new FixedFeeRule(value);
        };
    }
}
