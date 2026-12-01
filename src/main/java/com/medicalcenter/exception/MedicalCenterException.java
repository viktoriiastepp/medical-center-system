package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** Base class for every business-rule exception. Each subclass knows its HTTP status. */
public abstract class MedicalCenterException extends RuntimeException {

    private final HttpStatus status;

    protected MedicalCenterException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
