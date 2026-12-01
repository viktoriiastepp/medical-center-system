package com.medicalcenter.service.payment;

import java.math.BigDecimal;

/** Strategy for how much a specialist earns from a case's eligible actual cost. */
public interface PaymentRule {

    BigDecimal calculate(BigDecimal eligibleAmount);

    String describe();
}
