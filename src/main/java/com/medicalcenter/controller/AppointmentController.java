package com.medicalcenter.controller;

import com.medicalcenter.dto.AppointmentRequest;
import com.medicalcenter.dto.AppointmentResponse;
import com.medicalcenter.dto.ReminderLogResponse;
import com.medicalcenter.dto.RescheduleRequest;
import com.medicalcenter.dto.StatusChangeRequest;
import com.medicalcenter.repository.ReminderLogRepository;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.AppointmentService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final ReminderLogRepository reminderLogRepository;
    private final CurrentUserService currentUser;

    public AppointmentController(AppointmentService appointmentService, ReminderLogRepository reminderLogRepository,
                                 CurrentUserService currentUser) {
        this.appointmentService = appointmentService;
        this.reminderLogRepository = reminderLogRepository;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse create(@Valid @RequestBody AppointmentRequest request) {
        return AppointmentResponse.from(appointmentService.create(request, currentUser.current()));
    }

    @GetMapping
    public List<AppointmentResponse> forDay(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        return appointmentService.forDay(day).stream().map(AppointmentResponse::from).toList();
    }

    @GetMapping("/{code}")
    public AppointmentResponse get(@PathVariable("code") String code) {
        return AppointmentResponse.from(appointmentService.findByCode(code));
    }

    @PutMapping("/{code}/reschedule")
    public AppointmentResponse reschedule(@PathVariable("code") String code, @Valid @RequestBody RescheduleRequest request) {
        return AppointmentResponse.from(appointmentService.reschedule(code, request.startTime(),
                request.durationMinutes(), currentUser.current()));
    }

    @PutMapping("/{code}/status")
    public AppointmentResponse changeStatus(@PathVariable("code") String code, @Valid @RequestBody StatusChangeRequest request) {
        return AppointmentResponse.from(appointmentService.changeStatus(code, request.status(), currentUser.current()));
    }

    @DeleteMapping("/{code}")
    public AppointmentResponse cancel(@PathVariable("code") String code) {
        return AppointmentResponse.from(appointmentService.cancel(code, currentUser.current()));
    }

    @PostMapping("/{code}/reminder")
    public AppointmentResponse sendReminder(@PathVariable("code") String code) {
        return AppointmentResponse.from(appointmentService.sendReminder(code, currentUser.current()));
    }

    @GetMapping("/reminders")
    public List<ReminderLogResponse> reminderLog() {
        return reminderLogRepository.findAllByOrderBySentAtDesc().stream().map(ReminderLogResponse::from).toList();
    }
}
