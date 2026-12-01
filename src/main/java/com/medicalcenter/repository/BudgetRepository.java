package com.medicalcenter.repository;

import com.medicalcenter.model.Budget;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    Optional<Budget> findByPatientId(Long patientId);
}
