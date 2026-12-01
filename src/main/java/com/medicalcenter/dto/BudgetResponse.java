package com.medicalcenter.dto;

import com.medicalcenter.model.Budget;
import java.math.BigDecimal;

public record BudgetResponse(String patientCode, BigDecimal amount) {

    public static BudgetResponse from(Budget b) {
        return new BudgetResponse(b.getPatient().getCode(), b.getAmount());
    }
}
