package com.medicalcenter.dto;

import com.medicalcenter.model.PaymentStatus;
import com.medicalcenter.model.SpecialistPayout;
import java.math.BigDecimal;
import java.time.LocalDate;

/** One row of the specialist payment worksheet (Appendix F). */
public record PayoutResponse(Long id, String caseCode, String specialistName, BigDecimal eligibleAmount,
                             String rule, BigDecimal payment, PaymentStatus status, LocalDate calculatedOn) {

    public static PayoutResponse from(SpecialistPayout p) {
        return new PayoutResponse(p.getId(), p.getMedicalCase().getCode(), p.getSpecialist().getName(),
                p.getEligibleAmount(), p.getRuleDescription(), p.getAmount(), p.getStatus(), p.getCalculatedOn());
    }
}
