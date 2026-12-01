package com.medicalcenter.dto;

import com.medicalcenter.model.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(
        @NotNull(message = "Role is required")
        Role role) {
}
