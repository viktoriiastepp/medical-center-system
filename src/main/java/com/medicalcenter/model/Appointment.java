package com.medicalcenter.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** An appointment with one specialist (Appendix B). */
@Entity
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(optional = false)
    private Patient patient;

    @ManyToOne(optional = false)
    private Specialist specialist;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private int durationMinutes;

    private String type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentStatus status;

    private boolean reminderSent;

    protected Appointment() {
    }

    public Appointment(String code, Patient patient, Specialist specialist, LocalDateTime startTime,
                       int durationMinutes, String type, AppointmentStatus status) {
        this.code = code;
        this.patient = patient;
        this.specialist = specialist;
        this.startTime = startTime;
        this.durationMinutes = durationMinutes;
        this.type = type;
        this.status = status;
    }

    public LocalDateTime getEndTime() {
        return startTime.plusMinutes(durationMinutes);
    }

    /** True when this appointment's time range overlaps [start, end). Back-to-back slots do not overlap. */
    public boolean overlaps(LocalDateTime start, LocalDateTime end) {
        return startTime.isBefore(end) && start.isBefore(getEndTime());
    }

    public void reschedule(LocalDateTime newStart, int newDurationMinutes) {
        this.startTime = newStart;
        this.durationMinutes = newDurationMinutes;
        this.reminderSent = false;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public Patient getPatient() { return patient; }
    public Specialist getSpecialist() { return specialist; }
    public LocalDateTime getStartTime() { return startTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getType() { return type; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; }
    public boolean isReminderSent() { return reminderSent; }
    public void setReminderSent(boolean reminderSent) { this.reminderSent = reminderSent; }
}
