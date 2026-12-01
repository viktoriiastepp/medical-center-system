package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** A request breaks a business rule, such as a non-positive amount or an illegal status change. */
public class InvalidOperationException extends MedicalCenterException {

    public InvalidOperationException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
