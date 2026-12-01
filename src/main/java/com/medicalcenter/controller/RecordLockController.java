package com.medicalcenter.controller;

import com.medicalcenter.dto.LockStatusResponse;
import com.medicalcenter.model.Patient;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.PatientService;
import com.medicalcenter.service.RecordLockService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Request, check and release edit access to a patient's record. */
@RestController
@RequestMapping("/api/patients/{code}/lock")
public class RecordLockController {

    private final RecordLockService lockService;
    private final PatientService patientService;
    private final CurrentUserService currentUser;

    public RecordLockController(RecordLockService lockService, PatientService patientService,
                                CurrentUserService currentUser) {
        this.lockService = lockService;
        this.patientService = patientService;
        this.currentUser = currentUser;
    }

    @PostMapping
    public LockStatusResponse acquire(@PathVariable("code") String code) {
        Patient patient = patientService.findByCode(code);
        lockService.acquire(patient.getId(), currentUser.current().getUsername());
        return lockService.status(patient.getId());
    }

    @GetMapping
    public LockStatusResponse status(@PathVariable("code") String code) {
        return lockService.status(patientService.findByCode(code).getId());
    }

    @DeleteMapping
    public ResponseEntity<Void> release(@PathVariable("code") String code) {
        Patient patient = patientService.findByCode(code);
        lockService.release(patient.getId(), currentUser.current().getUsername());
        return ResponseEntity.noContent().build();
    }
}
