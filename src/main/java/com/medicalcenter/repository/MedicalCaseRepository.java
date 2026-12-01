package com.medicalcenter.repository;

import com.medicalcenter.model.CaseStatus;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.SpecialtyType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalCaseRepository extends JpaRepository<MedicalCase, Long> {

    Optional<MedicalCase> findByCode(String code);

    List<MedicalCase> findByPatientId(Long patientId);

    long countBySpecialty(SpecialtyType specialty);

    long countByStatusIn(Collection<CaseStatus> statuses);

    boolean existsBySpecialistId(Long specialistId);
}
