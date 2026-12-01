package com.medicalcenter.dto;

import com.medicalcenter.model.MedicalCase;

/** A case after a cost change, plus a budget warning when the patient has gone over budget. */
public record CaseCostResult(MedicalCase medicalCase, String warning) {
}
