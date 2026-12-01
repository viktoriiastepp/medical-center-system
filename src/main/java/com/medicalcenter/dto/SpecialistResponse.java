package com.medicalcenter.dto;

import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.SpecialtyType;

public record SpecialistResponse(Long id, String name, SpecialtyType specialty) {

    public static SpecialistResponse from(Specialist s) {
        return new SpecialistResponse(s.getId(), s.getName(), s.getSpecialty());
    }
}
