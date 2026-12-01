package com.medicalcenter.exception;

public class CaseNotFoundException extends ResourceNotFoundException {

    public CaseNotFoundException(String id) {
        super("No case found with ID " + id);
    }
}
