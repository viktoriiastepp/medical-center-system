package com.medicalcenter.controller;

import com.medicalcenter.dto.AppointmentResponse;
import com.medicalcenter.dto.PatientRequest;
import com.medicalcenter.dto.PatientResponse;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.AppointmentService;
import com.medicalcenter.service.PatientService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final CurrentUserService currentUser;

    public PatientController(PatientService patientService, AppointmentService appointmentService,
                             CurrentUserService currentUser) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse register(@Valid @RequestBody PatientRequest request) {
        return PatientResponse.from(patientService.register(request, currentUser.current()));
    }

    @GetMapping
    public List<PatientResponse> search(@RequestParam(name = "query", required = false) String query) {
        return patientService.search(query).stream().map(PatientResponse::from).toList();
    }

    @GetMapping("/{code}")
    public PatientResponse get(@PathVariable("code") String code) {
        return PatientResponse.from(patientService.findByCode(code));
    }

    @PutMapping("/{code}")
    public PatientResponse update(@PathVariable("code") String code, @Valid @RequestBody PatientRequest request) {
        return PatientResponse.from(patientService.update(code, request, currentUser.current()));
    }

    @GetMapping("/{code}/appointments")
    public List<AppointmentResponse> appointments(@PathVariable("code") String code) {
        patientService.findByCode(code);
        return appointmentService.forPatient(code).stream().map(AppointmentResponse::from).toList();
    }
}
