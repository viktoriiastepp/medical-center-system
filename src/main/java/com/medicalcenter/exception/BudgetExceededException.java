package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** A proposed cost goes over the patient's approved budget. */
public class BudgetExceededException extends MedicalCenterException {

    public BudgetExceededException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
