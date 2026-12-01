package com.medicalcenter.dto;

import com.medicalcenter.model.Appointment;
import com.medicalcenter.model.AppointmentStatus;
import java.time.LocalDateTime;

public record AppointmentResponse(
        String code, String patientCode, String patientName, Long specialistId, String specialistName,
        String department, LocalDateTime startTime, LocalDateTime endTime, int durationMinutes, String type,
        AppointmentStatus status, boolean reminderSent) {

    public static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(a.getCode(), a.getPatient().getCode(), a.getPatient().getFullName(),
                a.getSpecialist().getId(), a.getSpecialist().getName(), a.getSpecialist().getSpecialty().name(),
                a.getStartTime(), a.getEndTime(), a.getDurationMinutes(), a.getType(), a.getStatus(),
                a.isReminderSent());
    }
}
