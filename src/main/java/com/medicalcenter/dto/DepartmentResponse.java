package com.medicalcenter.dto;

import com.medicalcenter.model.Role;
import com.medicalcenter.model.SpecialtyType;

/** A specialty department (dentistry or podiatry). */
public record DepartmentResponse(String code, String name, Role specialistRole, String casePrefix) {

    public static DepartmentResponse from(SpecialtyType type) {
        String name = switch (type) {
            case DENTISTRY -> "Dentistry";
            case PODIATRY -> "Podiatry";
        };
        return new DepartmentResponse(type.name(), name, type.getSpecialistRole(), type.getCasePrefix());
    }
}
