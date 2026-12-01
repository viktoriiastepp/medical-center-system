package com.medicalcenter.service.notification;

import com.medicalcenter.model.Appointment;

/** Anything that can "send" a reminder. A real email or SMS sender would be another implementation. */
public interface NotificationSender {

    void send(Appointment appointment, String message);

    String channel();
}
