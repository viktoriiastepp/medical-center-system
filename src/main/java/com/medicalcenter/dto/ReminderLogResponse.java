package com.medicalcenter.dto;

import com.medicalcenter.model.ReminderLog;
import java.time.LocalDateTime;

public record ReminderLogResponse(String appointmentCode, String recipient, String channel, String message,
                                  LocalDateTime sentAt) {

    public static ReminderLogResponse from(ReminderLog r) {
        return new ReminderLogResponse(r.getAppointmentCode(), r.getRecipient(), r.getChannel(), r.getMessage(),
                r.getSentAt());
    }
}
