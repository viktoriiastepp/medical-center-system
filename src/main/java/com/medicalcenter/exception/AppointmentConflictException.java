package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** The specialist already has an overlapping appointment. */
public class AppointmentConflictException extends MedicalCenterException {

    public AppointmentConflictException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
