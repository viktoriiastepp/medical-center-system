package com.medicalcenter.repository;

import com.medicalcenter.model.ReminderLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderLogRepository extends JpaRepository<ReminderLog, Long> {

    List<ReminderLog> findAllByOrderBySentAtDesc();
}
