package com.medicalcenter.exception;

public class SpecialistNotFoundException extends ResourceNotFoundException {

    public SpecialistNotFoundException(String id) {
        super("No specialist found with ID " + id);
    }
}
