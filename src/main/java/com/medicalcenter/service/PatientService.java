package com.medicalcenter.service;

import com.medicalcenter.dto.PatientRequest;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.PatientNotFoundException;
import com.medicalcenter.model.Patient;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.PatientRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Register, search, view and update patients (Appendix A). */
@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final RecordLockService recordLockService;
    private final AccessControlService access;
    private final Clock clock;

    public PatientService(PatientRepository patientRepository, RecordLockService recordLockService,
                          AccessControlService access, Clock clock) {
        this.patientRepository = patientRepository;
        this.recordLockService = recordLockService;
        this.access = access;
        this.clock = clock;
    }

    @Transactional
    public Patient register(PatientRequest request, UserAccount actor) {
        access.requireRole(actor, "register patients", Role.RECEPTIONIST, Role.ADMIN);
        if (request.email() != null && patientRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("A patient with email " + request.email() + " already exists");
        }
        String code = nextCode();
        Patient patient = new Patient(code, request.firstName(), request.lastName(), request.dateOfBirth(),
                request.phone(), request.email(), request.address(), request.emergencyContact(),
                request.medicalInformation(), LocalDate.now(clock));
        return patientRepository.save(patient);
    }

    @Transactional(readOnly = true)
    public Patient findByCode(String code) {
        return patientRepository.findByCode(code).orElseThrow(() -> new PatientNotFoundException(code));
    }

    @Transactional(readOnly = true)
    public List<Patient> search(String query) {
        if (query == null || query.isBlank()) {
            return patientRepository.findAll();
        }
        String q = query.trim();
        return patientRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrCodeContainingIgnoreCase(q, q, q);
    }

    /** Updating the shared record requires holding its edit lock. */
    @Transactional
    public Patient update(String code, PatientRequest request, UserAccount actor) {
        access.requireRole(actor, "update patient details", Role.RECEPTIONIST, Role.ADMIN, Role.DENTIST, Role.PODIATRIST);
        Patient patient = findByCode(code);
        recordLockService.assertHeldBy(patient.getId(), actor.getUsername());
        if (request.email() != null && !request.email().equalsIgnoreCase(patient.getEmail())
                && patientRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("A patient with email " + request.email() + " already exists");
        }
        patient.setFirstName(request.firstName());
        patient.setLastName(request.lastName());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setPhone(request.phone());
        patient.setEmail(request.email());
        patient.setAddress(request.address());
        patient.setEmergencyContact(request.emergencyContact());
        patient.setMedicalInformation(request.medicalInformation());
        return patientRepository.save(patient);
    }

    String nextCode() {
        return String.format("PAT-%04d", patientRepository.count() + 1);
    }
}
