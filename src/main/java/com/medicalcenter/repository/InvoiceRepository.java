package com.medicalcenter.repository;

import com.medicalcenter.model.Invoice;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByMedicalCasePatientId(Long patientId);

    boolean existsByMedicalCaseId(Long caseId);
}
