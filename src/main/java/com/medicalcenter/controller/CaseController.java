package com.medicalcenter.controller;

import com.medicalcenter.dto.AmountRequest;
import com.medicalcenter.dto.CaseCostResult;
import com.medicalcenter.dto.CaseResponse;
import com.medicalcenter.dto.DentalCaseRequest;
import com.medicalcenter.dto.DentalRecordRequest;
import com.medicalcenter.dto.PodiatryCaseRequest;
import com.medicalcenter.dto.PodiatryRecordRequest;
import com.medicalcenter.dto.ReviewRequest;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.CaseService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService caseService;
    private final CurrentUserService currentUser;

    public CaseController(CaseService caseService, CurrentUserService currentUser) {
        this.caseService = caseService;
        this.currentUser = currentUser;
    }

    @PostMapping("/dental")
    @ResponseStatus(HttpStatus.CREATED)
    public CaseResponse createDental(@Valid @RequestBody DentalCaseRequest request) {
        UserAccount user = currentUser.current();
        return view(caseService.createDentalCase(request, user), user);
    }

    @PostMapping("/podiatry")
    @ResponseStatus(HttpStatus.CREATED)
    public CaseResponse createPodiatry(@Valid @RequestBody PodiatryCaseRequest request) {
        UserAccount user = currentUser.current();
        return view(caseService.createPodiatryCase(request, user), user);
    }

    @GetMapping("/{code}")
    public CaseResponse get(@PathVariable("code") String code) {
        return view(caseService.findByCode(code), currentUser.current());
    }

    @GetMapping
    public List<CaseResponse> forPatient(@RequestParam("patientCode") String patientCode) {
        UserAccount user = currentUser.current();
        return caseService.forPatient(patientCode).stream().map(c -> view(c, user)).toList();
    }

    @PutMapping("/{code}/dental-record")
    public CaseResponse updateDental(@PathVariable("code") String code, @Valid @RequestBody DentalRecordRequest request) {
        UserAccount user = currentUser.current();
        return view(caseService.updateDentalRecord(code, request, user), user);
    }

    @PutMapping("/{code}/podiatry-record")
    public CaseResponse updatePodiatry(@PathVariable("code") String code, @Valid @RequestBody PodiatryRecordRequest request) {
        UserAccount user = currentUser.current();
        return view(caseService.updatePodiatryRecord(code, request, user), user);
    }

    @PutMapping("/{code}/estimate")
    public CaseResponse updateEstimate(@PathVariable("code") String code, @Valid @RequestBody AmountRequest request) {
        UserAccount user = currentUser.current();
        return view(caseService.updateEstimate(code, request.amount(), user), user);
    }

    @PutMapping("/{code}/actual-cost")
    public CaseResponse recordActualCost(@PathVariable("code") String code, @Valid @RequestBody AmountRequest request) {
        UserAccount user = currentUser.current();
        CaseCostResult result = caseService.recordActualCost(code, request.amount(), user);
        return CaseResponse.from(result.medicalCase(), caseService.canViewClinicalRecord(user), result.warning());
    }

    @PostMapping("/{code}/complete")
    public CaseResponse complete(@PathVariable("code") String code) {
        UserAccount user = currentUser.current();
        return view(caseService.complete(code, user), user);
    }

    @PostMapping("/{code}/cancel")
    public CaseResponse cancel(@PathVariable("code") String code) {
        UserAccount user = currentUser.current();
        return view(caseService.cancel(code, user), user);
    }

    @PostMapping("/{code}/review")
    public CaseResponse review(@PathVariable("code") String code, @Valid @RequestBody ReviewRequest request) {
        UserAccount user = currentUser.current();
        return view(caseService.review(code, request.approve(), user), user);
    }

    private CaseResponse view(MedicalCase medicalCase, UserAccount user) {
        return CaseResponse.from(medicalCase, caseService.canViewClinicalRecord(user));
    }
}
