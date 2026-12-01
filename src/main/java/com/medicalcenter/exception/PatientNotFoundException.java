package com.medicalcenter.exception;

public class PatientNotFoundException extends ResourceNotFoundException {

    public PatientNotFoundException(String id) {
        super("No patient found with ID " + id);
    }
}
