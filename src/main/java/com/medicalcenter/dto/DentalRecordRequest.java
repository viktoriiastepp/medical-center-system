package com.medicalcenter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Dental clinical sheet fields (Appendix C). */
public record DentalRecordRequest(
        @NotNull(message = "Visit date is required") @PastOrPresent(message = "Visit date cannot be in the future") LocalDate visitDate,
        @NotBlank(message = "Diagnosis is required") String diagnosis,
        @NotBlank(message = "Treatment type is required") String treatmentType,
        @Size(max = 2000) String observations,
        @Size(max = 2000) String treatmentPlan,
        @Size(max = 2000) String doctorNotes,
        @NotBlank(message = "Affected teeth are required") String affectedTeeth,
        boolean xrayTaken) {
}
