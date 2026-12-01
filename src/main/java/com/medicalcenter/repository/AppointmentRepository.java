package com.medicalcenter.repository;

import com.medicalcenter.model.Appointment;
import com.medicalcenter.model.AppointmentStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByCode(String code);

    List<Appointment> findBySpecialistIdAndStatusIn(Long specialistId, Collection<AppointmentStatus> statuses);

    boolean existsBySpecialistId(Long specialistId);

    List<Appointment> findByStartTimeBetweenOrderByStartTime(LocalDateTime from, LocalDateTime to);

    List<Appointment> findByPatientCodeOrderByStartTime(String patientCode);

    List<Appointment> findByReminderSentFalseAndStatusInAndStartTimeBetween(
            Collection<AppointmentStatus> statuses, LocalDateTime from, LocalDateTime to);
}
