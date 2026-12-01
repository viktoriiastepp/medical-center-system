package com.medicalcenter.repository;

import com.medicalcenter.model.Patient;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByCode(String code);

    boolean existsByEmailIgnoreCase(String email);

    List<Patient> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrCodeContainingIgnoreCase(
            String firstName, String lastName, String code);
}
