package com.medicalcenter.service;

import com.medicalcenter.dto.CaseCostResult;
import com.medicalcenter.dto.DentalCaseRequest;
import com.medicalcenter.dto.DentalRecordRequest;
import com.medicalcenter.dto.PodiatryCaseRequest;
import com.medicalcenter.dto.PodiatryRecordRequest;
import com.medicalcenter.exception.CaseNotFoundException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.PatientNotFoundException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.ApprovalStatus;
import com.medicalcenter.model.CaseStatus;
import com.medicalcenter.model.ClinicalRecord;
import com.medicalcenter.model.DentalRecord;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.Patient;
import com.medicalcenter.model.PodiatryRecord;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.SpecialtyType;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.repository.SpecialistRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dental and podiatry cases (Appendices C, D, I).
 * Only the responsible specialist edits a case, and only while holding the patient's record lock.
 */
@Service
public class CaseService {

    private final MedicalCaseRepository caseRepository;
    private final PatientRepository patientRepository;
    private final SpecialistRepository specialistRepository;
    private final RecordLockService recordLockService;
    private final AccessControlService access;
    private final BudgetService budgetService;
    private final AuditService auditService;

    public CaseService(MedicalCaseRepository caseRepository, PatientRepository patientRepository,
                       SpecialistRepository specialistRepository, RecordLockService recordLockService,
                       AccessControlService access, BudgetService budgetService, AuditService auditService) {
        this.caseRepository = caseRepository;
        this.patientRepository = patientRepository;
        this.specialistRepository = specialistRepository;
        this.recordLockService = recordLockService;
        this.access = access;
        this.budgetService = budgetService;
        this.auditService = auditService;
    }

    @Transactional
    public MedicalCase createDentalCase(DentalCaseRequest request, UserAccount actor) {
        DentalRecordRequest r = request.record();
        DentalRecord record = new DentalRecord(r.visitDate(), r.diagnosis(), r.treatmentType(), r.observations(),
                r.treatmentPlan(), r.doctorNotes(), r.affectedTeeth(), r.xrayTaken());
        return createCase(request.patientCode(), record, request.estimatedCost(), actor);
    }

    @Transactional
    public MedicalCase createPodiatryCase(PodiatryCaseRequest request, UserAccount actor) {
        PodiatryRecordRequest r = request.record();
        PodiatryRecord record = new PodiatryRecord(r.visitDate(), r.diagnosis(), r.treatmentType(), r.observations(),
                r.treatmentPlan(), r.doctorNotes(), r.affectedArea(), r.gaitAssessment(), r.skinAndNailCondition());
        return createCase(request.patientCode(), record, request.estimatedCost(), actor);
    }

    @Transactional
    public MedicalCase updateDentalRecord(String code, DentalRecordRequest r, UserAccount actor) {
        MedicalCase medicalCase = editableCase(code, actor);
        if (!(medicalCase.getClinicalRecord() instanceof DentalRecord record)) {
            throw new InvalidOperationException("Case " + code + " is not a dental case");
        }
        applyCommon(record, r.visitDate(), r.diagnosis(), r.treatmentType(), r.observations(), r.treatmentPlan(),
                r.doctorNotes());
        record.setAffectedTeeth(r.affectedTeeth());
        record.setXrayTaken(r.xrayTaken());
        return caseRepository.save(medicalCase);
    }

    @Transactional
    public MedicalCase updatePodiatryRecord(String code, PodiatryRecordRequest r, UserAccount actor) {
        MedicalCase medicalCase = editableCase(code, actor);
        if (!(medicalCase.getClinicalRecord() instanceof PodiatryRecord record)) {
            throw new InvalidOperationException("Case " + code + " is not a podiatry case");
        }
        applyCommon(record, r.visitDate(), r.diagnosis(), r.treatmentType(), r.observations(), r.treatmentPlan(),
                r.doctorNotes());
        record.setAffectedArea(r.affectedArea());
        record.setGaitAssessment(r.gaitAssessment());
        record.setSkinAndNailCondition(r.skinAndNailCondition());
        return caseRepository.save(medicalCase);
    }

    @Transactional
    public MedicalCase updateEstimate(String code, BigDecimal estimate, UserAccount actor) {
        MedicalCase medicalCase = editableCase(code, actor);
        if (medicalCase.getStatus() == CaseStatus.COMPLETED || medicalCase.getStatus() == CaseStatus.CANCELLED) {
            throw new InvalidOperationException("Case " + code + " is " + medicalCase.getStatus()
                    + "; its estimate can no longer change");
        }
        BigDecimal value = Money.requirePositive(estimate, "Estimated cost");
        budgetService.ensureEstimateFits(medicalCase.getPatient(), medicalCase, value);
        BigDecimal old = medicalCase.getEstimatedCost();
        medicalCase.setEstimatedCost(value);
        auditService.record("MedicalCase", code, "estimatedCost", old, value, actor);
        return caseRepository.save(medicalCase);
    }

    /** Records the actual cost. Going over budget is allowed but returns a warning. */
    @Transactional
    public CaseCostResult recordActualCost(String code, BigDecimal actualCost, UserAccount actor) {
        MedicalCase medicalCase = editableCase(code, actor);
        if (medicalCase.getStatus() == CaseStatus.COMPLETED || medicalCase.getStatus() == CaseStatus.CANCELLED) {
            throw new InvalidOperationException("Case " + code + " is " + medicalCase.getStatus()
                    + "; its cost can no longer change");
        }
        BigDecimal value = Money.requirePositive(actualCost, "Actual cost");
        BigDecimal old = medicalCase.getActualCost();
        medicalCase.setActualCost(value);
        if (medicalCase.getStatus() == CaseStatus.OPEN) {
            medicalCase.setStatus(CaseStatus.IN_TREATMENT);
        }
        MedicalCase saved = caseRepository.save(medicalCase);
        auditService.record("MedicalCase", code, "actualCost", old, value, actor);
        String warning = budgetService.isOverBudget(medicalCase.getPatient())
                ? "Warning: this patient's actual costs now exceed their budget"
                : null;
        return new CaseCostResult(saved, warning);
    }

    @Transactional
    public MedicalCase complete(String code, UserAccount actor) {
        MedicalCase medicalCase = editableCase(code, actor);
        if (medicalCase.getActualCost() == null) {
            throw new InvalidOperationException("Record the actual cost before completing case " + code);
        }
        if (medicalCase.getStatus() == CaseStatus.CANCELLED || medicalCase.getStatus() == CaseStatus.COMPLETED) {
            throw new InvalidOperationException("Case " + code + " is already " + medicalCase.getStatus());
        }
        CaseStatus old = medicalCase.getStatus();
        medicalCase.setStatus(CaseStatus.COMPLETED);
        auditService.record("MedicalCase", code, "status", old, CaseStatus.COMPLETED, actor);
        return caseRepository.save(medicalCase);
    }

    @Transactional
    public MedicalCase cancel(String code, UserAccount actor) {
        MedicalCase medicalCase = editableCase(code, actor);
        if (medicalCase.getStatus() == CaseStatus.COMPLETED) {
            throw new InvalidOperationException("Case " + code + " is completed and cannot be cancelled");
        }
        CaseStatus old = medicalCase.getStatus();
        medicalCase.setStatus(CaseStatus.CANCELLED);
        auditService.record("MedicalCase", code, "status", old, CaseStatus.CANCELLED, actor);
        return caseRepository.save(medicalCase);
    }

    /** Finance approves or rejects a completed case for payment. */
    @Transactional
    public MedicalCase review(String code, boolean approve, UserAccount actor) {
        access.requireRole(actor, "approve cases", Role.FINANCE);
        MedicalCase medicalCase = findByCode(code);
        if (medicalCase.getStatus() != CaseStatus.COMPLETED) {
            throw new InvalidOperationException("Only completed cases can be reviewed; " + code + " is "
                    + medicalCase.getStatus());
        }
        ApprovalStatus old = medicalCase.getApproval();
        ApprovalStatus next = approve ? ApprovalStatus.APPROVED : ApprovalStatus.REJECTED;
        medicalCase.setApproval(next);
        auditService.record("MedicalCase", code, "approval", old, next, actor);
        return caseRepository.save(medicalCase);
    }

    @Transactional(readOnly = true)
    public MedicalCase findByCode(String code) {
        return caseRepository.findByCode(code).orElseThrow(() -> new CaseNotFoundException(code));
    }

    @Transactional(readOnly = true)
    public List<MedicalCase> forPatient(String patientCode) {
        Patient patient = patientRepository.findByCode(patientCode)
                .orElseThrow(() -> new PatientNotFoundException(patientCode));
        return caseRepository.findByPatientId(patient.getId());
    }

    public boolean canViewClinicalRecord(UserAccount actor) {
        return access.canViewClinicalRecord(actor);
    }

    private MedicalCase createCase(String patientCode, ClinicalRecord record, BigDecimal estimate, UserAccount actor) {
        SpecialtyType specialty = record.getSpecialty();
        access.requireRole(actor, "create " + specialty.name().toLowerCase() + " cases", specialty.getSpecialistRole());
        Specialist specialist = specialistRepository.findByUserAccountUsername(actor.getUsername())
                .filter(s -> s.getSpecialty() == specialty)
                .orElseThrow(() -> new UnauthorizedActionException(actor.getUsername()
                        + " is not registered as a " + specialty.name().toLowerCase() + " specialist"));
        Patient patient = patientRepository.findByCode(patientCode)
                .orElseThrow(() -> new PatientNotFoundException(patientCode));
        recordLockService.assertHeldBy(patient.getId(), actor.getUsername());
        BigDecimal value = Money.requirePositive(estimate, "Estimated cost");
        budgetService.ensureEstimateFits(patient, null, value);
        String code = String.format("%s-%03d", specialty.getCasePrefix(), caseRepository.countBySpecialty(specialty) + 1);
        MedicalCase saved = caseRepository.save(new MedicalCase(code, patient, specialist, record, value));
        auditService.record("MedicalCase", code, "estimatedCost", null, value, actor);
        return saved;
    }

    /** Loads a case and checks the caller is its specialist and holds the patient's lock. */
    private MedicalCase editableCase(String code, UserAccount actor) {
        MedicalCase medicalCase = findByCode(code);
        access.requireCanEditCase(actor, medicalCase);
        recordLockService.assertHeldBy(medicalCase.getPatient().getId(), actor.getUsername());
        return medicalCase;
    }

    private static void applyCommon(ClinicalRecord record, LocalDate visitDate, String diagnosis,
                                    String treatmentType, String observations, String treatmentPlan, String notes) {
        record.setVisitDate(visitDate);
        record.setDiagnosis(diagnosis);
        record.setTreatmentType(treatmentType);
        record.setObservations(observations);
        record.setTreatmentPlan(treatmentPlan);
        record.setDoctorNotes(notes);
    }
}
