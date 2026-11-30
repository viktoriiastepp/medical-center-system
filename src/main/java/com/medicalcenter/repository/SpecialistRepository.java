package com.medicalcenter.repository;

import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.SpecialtyType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialistRepository extends JpaRepository<Specialist, Long> {

    Optional<Specialist> findByUserAccountUsername(String username);

    List<Specialist> findBySpecialty(SpecialtyType specialty);
}
