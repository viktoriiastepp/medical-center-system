package com.medicalcenter.dto;

import com.medicalcenter.model.AppointmentStatus;
import jakarta.validation.constraints.NotNull;

public record StatusChangeRequest(@NotNull(message = "Status is required") AppointmentStatus status) {
}
