package com.medicalcenter.exception;

import org.springframework.http.HttpStatus;

/** Another user holds the edit lock on the patient record, or the caller does not hold it. */
public class RecordLockedException extends MedicalCenterException {

    public RecordLockedException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
