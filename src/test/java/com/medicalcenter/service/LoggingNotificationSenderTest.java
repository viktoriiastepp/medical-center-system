package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

import com.medicalcenter.TestData;
import com.medicalcenter.model.AppointmentStatus;
import com.medicalcenter.model.ReminderLog;
import com.medicalcenter.repository.ReminderLogRepository;
import com.medicalcenter.service.notification.LoggingNotificationSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoggingNotificationSenderTest {

    @Mock ReminderLogRepository reminderLogRepository;

    @Test
    void send_writesReminderToTheLogTable() {
        LoggingNotificationSender sender = new LoggingNotificationSender(reminderLogRepository, TestData.CLOCK);

        sender.send(TestData.appointment(1L, "APT-1001", TestData.NOW.plusDays(1), 45, AppointmentStatus.CONFIRMED),
                "Reminder: see you tomorrow");

        ArgumentCaptor<ReminderLog> saved = ArgumentCaptor.forClass(ReminderLog.class);
        verify(reminderLogRepository).save(saved.capture());
        assertEquals("APT-1001", saved.getValue().getAppointmentCode());
        assertEquals("john@example.com", saved.getValue().getRecipient());
        assertEquals(TestData.NOW, saved.getValue().getSentAt());
    }
}
