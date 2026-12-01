package com.medicalcenter.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

public record RescheduleRequest(
        @NotNull(message = "New start time is required") @Future(message = "New start time must be in the future") LocalDateTime startTime,
        @Positive(message = "Duration must be greater than zero") @Max(480) int durationMinutes) {
}
