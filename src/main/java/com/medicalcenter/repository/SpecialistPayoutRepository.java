package com.medicalcenter.repository;

import com.medicalcenter.model.SpecialistPayout;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialistPayoutRepository extends JpaRepository<SpecialistPayout, Long> {

    boolean existsByMedicalCaseId(Long caseId);

    List<SpecialistPayout> findBySpecialistId(Long specialistId);
}
