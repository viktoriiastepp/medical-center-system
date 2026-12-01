package com.medicalcenter.dto;

import com.medicalcenter.model.Invoice;
import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceResponse(String code, String caseCode, String patientCode, BigDecimal amount, LocalDate issuedOn) {

    public static InvoiceResponse from(Invoice i) {
        return new InvoiceResponse(i.getCode(), i.getMedicalCase().getCode(),
                i.getMedicalCase().getPatient().getCode(), i.getAmount(), i.getIssuedOn());
    }
}
