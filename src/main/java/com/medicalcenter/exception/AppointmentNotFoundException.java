package com.medicalcenter.exception;

public class AppointmentNotFoundException extends ResourceNotFoundException {

    public AppointmentNotFoundException(String id) {
        super("No appointment found with ID " + id);
    }
}
