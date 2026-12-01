package com.medicalcenter.dto;

import jakarta.validation.constraints.NotNull;

public record ReviewRequest(@NotNull(message = "approve must be true or false") Boolean approve) {
}
