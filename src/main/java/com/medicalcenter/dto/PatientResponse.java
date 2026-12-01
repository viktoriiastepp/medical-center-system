package com.medicalcenter.dto;

import com.medicalcenter.model.Patient;
import java.time.LocalDate;

public record PatientResponse(
        String code, String firstName, String lastName, LocalDate dateOfBirth, String phone, String email,
        String address, String emergencyContact, String medicalInformation, LocalDate registrationDate) {

    public static PatientResponse from(Patient p) {
        return new PatientResponse(p.getCode(), p.getFirstName(), p.getLastName(), p.getDateOfBirth(), p.getPhone(),
                p.getEmail(), p.getAddress(), p.getEmergencyContact(), p.getMedicalInformation(),
                p.getRegistrationDate());
    }
}
