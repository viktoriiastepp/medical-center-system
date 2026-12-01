package com.medicalcenter.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

/** Appointment booking form (Appendix B). */
public record AppointmentRequest(
        @NotBlank(message = "Patient code is required") String patientCode,
        @NotNull(message = "Specialist ID is required") Long specialistId,
        @NotNull(message = "Start time is required") @Future(message = "Start time must be in the future") LocalDateTime startTime,
        @Positive(message = "Duration must be greater than zero") @Max(value = 480, message = "Duration cannot exceed 8 hours") int durationMinutes,
        @NotBlank(message = "Appointment type is required") String type,
        boolean confirmed) {
}
