package com.medicalcenter.controller;

import com.medicalcenter.dto.SpecialistResponse;
import com.medicalcenter.repository.SpecialistRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/specialists")
public class SpecialistController {

    private final SpecialistRepository specialistRepository;

    public SpecialistController(SpecialistRepository specialistRepository) {
        this.specialistRepository = specialistRepository;
    }

    @GetMapping
    public List<SpecialistResponse> list() {
        return specialistRepository.findAll().stream().map(SpecialistResponse::from).toList();
    }
}
