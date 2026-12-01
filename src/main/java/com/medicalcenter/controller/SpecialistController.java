package com.medicalcenter.controller;

import com.medicalcenter.dto.DepartmentResponse;
import com.medicalcenter.dto.SpecialistRequest;
import com.medicalcenter.dto.SpecialistResponse;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.SpecialistAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SpecialistController {

    private final SpecialistAdminService specialistAdminService;
    private final CurrentUserService currentUser;

    public SpecialistController(SpecialistAdminService specialistAdminService, CurrentUserService currentUser) {
        this.specialistAdminService = specialistAdminService;
        this.currentUser = currentUser;
    }

    @GetMapping("/specialists")
    public List<SpecialistResponse> list() {
        return specialistAdminService.list().stream().map(SpecialistResponse::from).toList();
    }

    @PostMapping("/specialists")
    @ResponseStatus(HttpStatus.CREATED)
    public SpecialistResponse create(@Valid @RequestBody SpecialistRequest request) {
        return SpecialistResponse.from(specialistAdminService.create(request, currentUser.current()));
    }

    @PutMapping("/specialists/{id}")
    public SpecialistResponse update(@PathVariable("id") Long id, @Valid @RequestBody SpecialistRequest request) {
        return SpecialistResponse.from(specialistAdminService.update(id, request, currentUser.current()));
    }

    /** Departments are the specialty types (dentistry, podiatry). */
    @GetMapping("/departments")
    public List<DepartmentResponse> departments() {
        return specialistAdminService.departments().stream().map(DepartmentResponse::from).toList();
    }
}
