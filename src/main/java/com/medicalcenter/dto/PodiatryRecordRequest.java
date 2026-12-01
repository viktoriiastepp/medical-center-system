package com.medicalcenter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Podiatry clinical sheet fields (Appendix D). */
public record PodiatryRecordRequest(
        @NotNull(message = "Visit date is required") @PastOrPresent(message = "Visit date cannot be in the future") LocalDate visitDate,
        @NotBlank(message = "Diagnosis is required") String diagnosis,
        @NotBlank(message = "Treatment type is required") String treatmentType,
        @Size(max = 2000) String observations,
        @Size(max = 2000) String treatmentPlan,
        @Size(max = 2000) String doctorNotes,
        @NotBlank(message = "Affected area is required") String affectedArea,
        @Size(max = 500) String gaitAssessment,
        @Size(max = 500) String skinAndNailCondition) {
}
