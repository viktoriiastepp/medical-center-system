package com.medicalcenter.dto;

import com.medicalcenter.model.SpecialtyType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Create or update a specialist. username links them to an existing login (dentist/podiatrist). */
public record SpecialistRequest(
        @NotBlank(message = "Name is required")
        String name,
        @NotNull(message = "Specialty (department) is required")
        SpecialtyType specialty,
        @NotBlank(message = "Username of the linked account is required")
        String username) {
}
