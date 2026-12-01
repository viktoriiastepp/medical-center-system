package com.medicalcenter.dto;

import com.medicalcenter.model.Payment;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentResponse(Long id, String patientCode, BigDecimal amount, String method, LocalDate paidOn) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getPatient().getCode(), p.getAmount(), p.getMethod(), p.getPaidOn());
    }
}
