package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** A user acts outside their role, such as editing another specialty's case. */
public class UnauthorizedActionException extends MedicalCenterException {

    public UnauthorizedActionException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
