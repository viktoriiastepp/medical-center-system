package com.medicalcenter.service;

import com.medicalcenter.dto.AppointmentRequest;
import com.medicalcenter.exception.AppointmentConflictException;
import com.medicalcenter.exception.AppointmentNotFoundException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.PatientNotFoundException;
import com.medicalcenter.exception.SpecialistNotFoundException;
import com.medicalcenter.model.Appointment;
import com.medicalcenter.model.AppointmentStatus;
import com.medicalcenter.model.Patient;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.AppointmentRepository;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.repository.SpecialistRepository;
import com.medicalcenter.service.notification.NotificationSender;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Create, reschedule and cancel appointments; reject overlaps; send reminders (Appendix B). */
@Service
public class AppointmentService {

    private static final Set<AppointmentStatus> ACTIVE = EnumSet.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final SpecialistRepository specialistRepository;
    private final NotificationSender notificationSender;
    private final AccessControlService access;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointmentRepository, PatientRepository patientRepository,
                              SpecialistRepository specialistRepository, NotificationSender notificationSender,
                              AccessControlService access, Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.specialistRepository = specialistRepository;
        this.notificationSender = notificationSender;
        this.access = access;
        this.clock = clock;
    }

    @Transactional
    public Appointment create(AppointmentRequest request, UserAccount actor) {
        access.requireRole(actor, "book appointments", Role.RECEPTIONIST, Role.ADMIN);
        requireFuture(request.startTime());
        Patient patient = patientRepository.findByCode(request.patientCode())
                .orElseThrow(() -> new PatientNotFoundException(request.patientCode()));
        Specialist specialist = specialistRepository.findById(request.specialistId())
                .orElseThrow(() -> new SpecialistNotFoundException(String.valueOf(request.specialistId())));
        checkConflict(specialist, request.startTime(), request.durationMinutes(), null);
        AppointmentStatus status = request.confirmed() ? AppointmentStatus.CONFIRMED : AppointmentStatus.PENDING;
        Appointment appointment = new Appointment(nextCode(), patient, specialist, request.startTime(),
                request.durationMinutes(), request.type(), status);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment reschedule(String code, LocalDateTime newStart, int durationMinutes, UserAccount actor) {
        access.requireRole(actor, "reschedule appointments", Role.RECEPTIONIST, Role.ADMIN);
        Appointment appointment = findByCode(code);
        if (appointment.getStatus().isFinal()) {
            throw new InvalidOperationException("Appointment " + code + " is " + appointment.getStatus()
                    + " and cannot be rescheduled");
        }
        requireFuture(newStart);
        checkConflict(appointment.getSpecialist(), newStart, durationMinutes, appointment.getId());
        appointment.reschedule(newStart, durationMinutes);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment cancel(String code, UserAccount actor) {
        return changeStatus(code, AppointmentStatus.CANCELLED, actor);
    }

    /** Confirm, complete, cancel or mark as missed. Final statuses cannot change again. */
    @Transactional
    public Appointment changeStatus(String code, AppointmentStatus newStatus, UserAccount actor) {
        access.requireRole(actor, "change appointment status", Role.RECEPTIONIST, Role.ADMIN);
        Appointment appointment = findByCode(code);
        if (appointment.getStatus().isFinal()) {
            throw new InvalidOperationException("Appointment " + code + " is already " + appointment.getStatus());
        }
        if (newStatus == AppointmentStatus.PENDING) {
            throw new InvalidOperationException("An appointment cannot be moved back to PENDING");
        }
        appointment.setStatus(newStatus);
        return appointmentRepository.save(appointment);
    }

    @Transactional(readOnly = true)
    public Appointment findByCode(String code) {
        return appointmentRepository.findByCode(code).orElseThrow(() -> new AppointmentNotFoundException(code));
    }

    @Transactional(readOnly = true)
    public List<Appointment> forDay(LocalDate day) {
        return appointmentRepository.findByStartTimeBetweenOrderByStartTime(day.atStartOfDay(),
                day.plusDays(1).atStartOfDay());
    }

    @Transactional(readOnly = true)
    public List<Appointment> forPatient(String patientCode) {
        return appointmentRepository.findByPatientCodeOrderByStartTime(patientCode);
    }

    /** Sends a reminder for one appointment, unless it has been cancelled or already happened. */
    @Transactional
    public Appointment sendReminder(String code, UserAccount actor) {
        access.requireRole(actor, "send reminders", Role.RECEPTIONIST, Role.ADMIN);
        Appointment appointment = findByCode(code);
        if (!appointment.getStatus().blocksTime()) {
            throw new InvalidOperationException("No reminder is sent for a " + appointment.getStatus() + " appointment");
        }
        remind(appointment);
        return appointmentRepository.save(appointment);
    }

    /** Runs every hour: reminds patients of active appointments in the next 24 hours. */
    @Scheduled(fixedRate = 3_600_000, initialDelay = 30_000)
    @Transactional
    public int sendDueReminders() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Appointment> due = appointmentRepository
                .findByReminderSentFalseAndStatusInAndStartTimeBetween(ACTIVE, now, now.plusHours(24));
        due.forEach(this::remind);
        appointmentRepository.saveAll(due);
        return due.size();
    }

    /** Rejects the slot if the specialist has another active appointment that overlaps it. */
    void checkConflict(Specialist specialist, LocalDateTime start, int durationMinutes, Long ignoreAppointmentId) {
        if (durationMinutes <= 0) {
            throw new InvalidOperationException("Duration must be greater than zero");
        }
        LocalDateTime end = start.plusMinutes(durationMinutes);
        appointmentRepository.findBySpecialistIdAndStatusIn(specialist.getId(), ACTIVE).stream()
                .filter(a -> a.getStatus().blocksTime())
                .filter(a -> ignoreAppointmentId == null || !ignoreAppointmentId.equals(a.getId()))
                .filter(a -> a.overlaps(start, end))
                .findFirst()
                .ifPresent(clash -> {
                    throw new AppointmentConflictException(specialist.getName() + " already has appointment "
                            + clash.getCode() + " from " + WHEN.format(clash.getStartTime()) + " to "
                            + WHEN.format(clash.getEndTime()));
                });
    }

    private void remind(Appointment appointment) {
        String message = "Reminder: " + appointment.getPatient().getFullName() + ", you have an appointment with "
                + appointment.getSpecialist().getName() + " on " + WHEN.format(appointment.getStartTime()) + ".";
        notificationSender.send(appointment, message);
        appointment.setReminderSent(true);
    }

    private void requireFuture(LocalDateTime start) {
        if (start == null || !start.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidOperationException("Appointments must be booked in the future");
        }
    }

    private String nextCode() {
        return "APT-" + (1001 + appointmentRepository.count());
    }
}
