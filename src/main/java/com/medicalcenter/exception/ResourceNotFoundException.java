package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** Base class for "no record with this ID" errors (404). */
public class ResourceNotFoundException extends MedicalCenterException {

    public ResourceNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
