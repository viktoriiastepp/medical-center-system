package com.medicalcenter.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Opens a new podiatry case for a patient. */
public record PodiatryCaseRequest(
        @NotBlank(message = "Patient code is required") String patientCode,
        @NotNull(message = "Estimated cost is required") @Positive(message = "Estimated cost must be greater than zero") BigDecimal estimatedCost,
        @NotNull(message = "Clinical record is required") @Valid PodiatryRecordRequest record) {
}
