package com.medicalcenter.service.notification;

import com.medicalcenter.model.Appointment;
import com.medicalcenter.model.ReminderLog;
import com.medicalcenter.repository.ReminderLogRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Mock sender: writes the reminder to the console log and to the reminder_log table. No real email is sent. */
@Component
public class LoggingNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationSender.class);

    private final ReminderLogRepository reminderLogRepository;
    private final Clock clock;

    public LoggingNotificationSender(ReminderLogRepository reminderLogRepository, Clock clock) {
        this.reminderLogRepository = reminderLogRepository;
        this.clock = clock;
    }

    @Override
    public void send(Appointment appointment, String message) {
        String recipient = appointment.getPatient().getEmail() != null
                ? appointment.getPatient().getEmail()
                : appointment.getPatient().getPhone();
        log.info("[REMINDER via {}] to {}: {}", channel(), recipient, message);
        reminderLogRepository.save(new ReminderLog(appointment.getCode(), recipient, channel(), message,
                LocalDateTime.now(clock)));
    }

    @Override
    public String channel() {
        return "EMAIL (mock)";
    }
}
