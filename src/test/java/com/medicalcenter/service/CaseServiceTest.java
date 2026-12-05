package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.CaseCostResult;
import com.medicalcenter.dto.CaseResponse;
import com.medicalcenter.dto.DentalCaseRequest;
import com.medicalcenter.dto.DentalRecordRequest;
import com.medicalcenter.exception.BudgetExceededException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.RecordLockedException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.*;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.repository.SpecialistRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CaseServiceTest {

    @Mock MedicalCaseRepository caseRepository;
    @Mock PatientRepository patientRepository;
    @Mock SpecialistRepository specialistRepository;
    @Mock RecordLockService recordLockService;
    @Mock BudgetService budgetService;
    @Mock AuditService auditService;

    CaseService service;

    @BeforeEach
    void setUp() {
        service = new CaseService(caseRepository, patientRepository, specialistRepository, recordLockService,
                new AccessControlService(), budgetService, auditService);
        when(patientRepository.findByCode("PAT-0001")).thenReturn(Optional.of(TestData.john()));
        when(specialistRepository.findByUserAccountUsername("dr.brown")).thenReturn(Optional.of(TestData.brown()));
        when(specialistRepository.findByUserAccountUsername("dr.wilson")).thenReturn(Optional.of(TestData.wilson()));
        when(caseRepository.save(any(MedicalCase.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private DentalRecordRequest dentalRecord(String diagnosis) {
        return new DentalRecordRequest(LocalDate.of(2026, 11, 30), diagnosis, "Restoration", "Cavities",
                "Restoration; follow-up", null, "16, 17", true);
    }

    private DentalCaseRequest dentalCase(String estimate) {
        return new DentalCaseRequest("PAT-0001", new BigDecimal(estimate), dentalRecord("Dental caries"));
    }

    private void stored(MedicalCase medicalCase) {
        when(caseRepository.findByCode(medicalCase.getCode())).thenReturn(Optional.of(medicalCase));
    }

    @Test
    void createDentalCase_storesDentalFieldsAndGeneratesCode() {
        when(caseRepository.countBySpecialty(SpecialtyType.DENTISTRY)).thenReturn(1L);

        MedicalCase created = service.createDentalCase(dentalCase("200"), TestData.dentist());

        assertEquals("DEN-002", created.getCode());
        assertEquals(SpecialtyType.DENTISTRY, created.getSpecialty());
        DentalRecord record = assertInstanceOf(DentalRecord.class, created.getClinicalRecord());
        assertEquals("16, 17", record.getAffectedTeeth());
        verify(recordLockService).assertHeldBy(1L, "dr.brown");
    }

    @Test
    void createDentalCase_rejectsPodiatrist() {
        assertThrows(UnauthorizedActionException.class,
                () -> service.createDentalCase(dentalCase("200"), TestData.podiatrist()));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void createDentalCase_requiresTheRecordLock() {
        doThrow(new RecordLockedException("locked")).when(recordLockService).assertHeldBy(1L, "dr.brown");

        assertThrows(RecordLockedException.class,
                () -> service.createDentalCase(dentalCase("200"), TestData.dentist()));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void createDentalCase_rejectsEstimateOverBudget() {
        doThrow(new BudgetExceededException("over budget"))
                .when(budgetService).ensureEstimateFits(any(), isNull(), any());

        assertThrows(BudgetExceededException.class,
                () -> service.createDentalCase(dentalCase("900"), TestData.dentist()));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void podiatrist_cannotEditDentalCase() {
        stored(TestData.openDentalCase());

        assertThrows(UnauthorizedActionException.class,
                () -> service.updateDentalRecord("DEN-002", dentalRecord("Changed"), TestData.podiatrist()));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void anotherDentist_cannotEditCaseTheyAreNotResponsibleFor() {
        stored(TestData.openDentalCase());
        UserAccount otherDentist = TestData.user(9L, "dr.lee", Role.DENTIST);

        assertThrows(UnauthorizedActionException.class,
                () -> service.updateDentalRecord("DEN-002", dentalRecord("Changed"), otherDentist));
    }

    @Test
    void dentist_canEditOwnCase() {
        stored(TestData.openDentalCase());

        MedicalCase updated = service.updateDentalRecord("DEN-002", dentalRecord("Gingivitis"), TestData.dentist());

        assertEquals("Gingivitis", updated.getClinicalRecord().getDiagnosis());
        verify(recordLockService).assertHeldBy(1L, "dr.brown");
    }

    @Test
    void receptionist_cannotSeeClinicalNotes() {
        MedicalCase medicalCase = TestData.completedApprovedDental();
        boolean receptionCanSee = service.canViewClinicalRecord(TestData.receptionist());

        CaseResponse view = CaseResponse.from(medicalCase, receptionCanSee);

        assertFalse(receptionCanSee);
        assertNull(view.clinicalRecord());
        assertTrue(view.clinicalRecordHidden());
        assertFalse(service.canViewClinicalRecord(TestData.finance()));
        assertTrue(service.canViewClinicalRecord(TestData.dentist()));
    }

    @Test
    void recordActualCost_warnsWhenPatientGoesOverBudget() {
        stored(TestData.openDentalCase());
        when(budgetService.isOverBudget(any())).thenReturn(true);

        CaseCostResult result = service.recordActualCost("DEN-002", new BigDecimal("650"), TestData.dentist());

        assertNotNull(result.warning());
        assertEquals(CaseStatus.IN_TREATMENT, result.medicalCase().getStatus());
        verify(auditService).record(eq("MedicalCase"), eq("DEN-002"), eq("actualCost"), isNull(),
                eq(new BigDecimal("650.00")), any());
    }

    @Test
    void recordActualCost_rejectsZeroAmount() {
        stored(TestData.openDentalCase());

        assertThrows(InvalidOperationException.class,
                () -> service.recordActualCost("DEN-002", BigDecimal.ZERO, TestData.dentist()));
    }

    @Test
    void updateEstimate_rejectsCompletedCase() {
        stored(TestData.dentalCase("DEN-001", CaseStatus.COMPLETED, ApprovalStatus.APPROVED, "200", "180"));

        InvalidOperationException ex = assertThrows(InvalidOperationException.class,
                () -> service.updateEstimate("DEN-001", new BigDecimal("100"), TestData.dentist()));

        assertTrue(ex.getMessage().contains("COMPLETED"));
        assertTrue(ex.getMessage().contains("estimate can no longer change"));
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    void complete_rejectsCaseWithoutActualCost() {
        stored(TestData.openDentalCase());

        assertThrows(InvalidOperationException.class, () -> service.complete("DEN-002", TestData.dentist()));
    }

    @Test
    void review_onlyFinanceCanApprove() {
        stored(TestData.dentalCase("DEN-003", CaseStatus.COMPLETED, ApprovalStatus.PENDING, "200", "180"));

        assertThrows(UnauthorizedActionException.class, () -> service.review("DEN-003", true, TestData.dentist()));
    }

    @Test
    void review_rejectsCaseThatIsNotCompleted() {
        stored(TestData.openDentalCase());

        assertThrows(InvalidOperationException.class, () -> service.review("DEN-002", true, TestData.finance()));
    }

    @Test
    void review_approvesCompletedCaseAndWritesAudit() {
        stored(TestData.dentalCase("DEN-003", CaseStatus.COMPLETED, ApprovalStatus.PENDING, "200", "180"));

        MedicalCase approved = service.review("DEN-003", true, TestData.finance());

        assertEquals(ApprovalStatus.APPROVED, approved.getApproval());
        verify(auditService).record(eq("MedicalCase"), eq("DEN-003"), eq("approval"), eq(ApprovalStatus.PENDING),
                eq(ApprovalStatus.APPROVED), any());
    }
}
