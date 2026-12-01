package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** A payment is requested for a case that is not completed and approved. */
public class CaseNotEligibleException extends MedicalCenterException {

    public CaseNotEligibleException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
