package com.medicalcenter.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A record of each mock reminder "sent". */
@Entity
public class ReminderLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String appointmentCode;

    private String recipient;
    private String channel;

    @Column(length = 500)
    private String message;

    private LocalDateTime sentAt;

    protected ReminderLog() {
    }

    public ReminderLog(String appointmentCode, String recipient, String channel, String message, LocalDateTime sentAt) {
        this.appointmentCode = appointmentCode;
        this.recipient = recipient;
        this.channel = channel;
        this.message = message;
        this.sentAt = sentAt;
    }

    public Long getId() { return id; }
    public String getAppointmentCode() { return appointmentCode; }
    public String getRecipient() { return recipient; }
    public String getChannel() { return channel; }
    public String getMessage() { return message; }
    public LocalDateTime getSentAt() { return sentAt; }
}
