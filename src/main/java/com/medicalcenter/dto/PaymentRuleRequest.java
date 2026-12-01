package com.medicalcenter.dto;

import com.medicalcenter.model.PaymentRuleType;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Range checks (0-100%, no negative fee) live in the rule classes so they also apply outside the API. */
public record PaymentRuleRequest(
        @NotNull(message = "Rule type is required") PaymentRuleType type,
        @NotNull(message = "Rule value is required") BigDecimal value) {
}
