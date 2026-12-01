package com.medicalcenter.repository;

import com.medicalcenter.model.RecordLock;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecordLockRepository extends JpaRepository<RecordLock, Long> {

    Optional<RecordLock> findByPatientId(Long patientId);
}
