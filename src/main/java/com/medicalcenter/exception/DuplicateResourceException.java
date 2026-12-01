package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** A unique value, such as a patient's email, is already in use. */
public class DuplicateResourceException extends MedicalCenterException {

    public DuplicateResourceException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
