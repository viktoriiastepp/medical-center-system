package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.exception.CaseNotEligibleException;
import com.medicalcenter.exception.CaseNotFoundException;
import com.medicalcenter.exception.InvalidPaymentRuleException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.*;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.PaymentRuleConfigRepository;
import com.medicalcenter.repository.SpecialistPayoutRepository;
import com.medicalcenter.service.payment.FixedFeeRule;
import com.medicalcenter.service.payment.PercentageRule;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** Appendix F: 60% of eligible actual cost, only for completed and approved cases. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SpecialistPaymentServiceTest {

    @Mock MedicalCaseRepository caseRepository;
    @Mock PaymentRuleConfigRepository ruleRepository;
    @Mock SpecialistPayoutRepository payoutRepository;
    @Mock AuditService auditService;

    SpecialistPaymentService service;

    @BeforeEach
    void setUp() {
        service = new SpecialistPaymentService(caseRepository, ruleRepository, payoutRepository,
                new AccessControlService(), auditService, TestData.CLOCK);
        when(ruleRepository.findFirstByActiveTrue()).thenReturn(Optional.empty());
        when(payoutRepository.save(any(SpecialistPayout.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void stored(MedicalCase medicalCase) {
        when(caseRepository.findByCode(medicalCase.getCode())).thenReturn(Optional.of(medicalCase));
    }

    @Test
    void calculatePayment_appliesPercentageToActualCost() {
        // Arrange
        stored(TestData.completedApprovedDental());
        // Act
        BigDecimal payment = service.calculatePayment("DEN-001", new PercentageRule(60));
        // Assert: 60% of €180 is €108
        assertEquals(new BigDecimal("108.00"), payment);
    }

    @Test
    void calculatePayment_appliesFixedFee() {
        stored(TestData.completedApprovedPodiatry());

        assertEquals(new BigDecimal("50.00"), service.calculatePayment("POD-001", new FixedFeeRule(new BigDecimal("50"))));
    }

    @Test
    void calculatePayment_rejectsCaseThatIsNotCompleted() {
        stored(TestData.podiatryCase("POD-002", CaseStatus.IN_TREATMENT, ApprovalStatus.PENDING, "140", "120"));

        assertThrows(CaseNotEligibleException.class, () -> service.calculatePayment("POD-002", new PercentageRule(60)));
    }

    @Test
    void calculatePayment_rejectsCompletedCaseThatIsNotApproved() {
        stored(TestData.dentalCase("DEN-003", CaseStatus.COMPLETED, ApprovalStatus.PENDING, "200", "180"));

        assertThrows(CaseNotEligibleException.class, () -> service.calculatePayment("DEN-003", new PercentageRule(60)));
    }

    @Test
    void calculatePayment_throwsWhenCaseUnknown() {
        when(caseRepository.findByCode("DEN-999")).thenReturn(Optional.empty());

        assertThrows(CaseNotFoundException.class, () -> service.calculatePayment("DEN-999", new PercentageRule(60)));
    }

    @Test
    void percentageRule_rejectsRateAbove100() {
        assertThrows(InvalidPaymentRuleException.class, () -> new PercentageRule(101));
    }

    @Test
    void percentageRule_rejectsNegativeRate() {
        assertThrows(InvalidPaymentRuleException.class, () -> new PercentageRule(-5));
    }

    @Test
    void fixedFeeRule_rejectsNegativeFee() {
        assertThrows(InvalidPaymentRuleException.class, () -> new FixedFeeRule(new BigDecimal("-1")));
    }

    @Test
    void fixedFeeRule_neverPaysMoreThanTheCaseEarned() {
        assertEquals(new BigDecimal("120.00"), new FixedFeeRule(new BigDecimal("200")).calculate(new BigDecimal("120")));
    }

    @Test
    void generatePayouts_paysOnlyEligibleCases() {
        MedicalCase open = TestData.podiatryCase("POD-002", CaseStatus.OPEN, ApprovalStatus.PENDING, "90", null);
        when(caseRepository.findAll()).thenReturn(List.of(TestData.completedApprovedDental(),
                TestData.completedApprovedPodiatry(), open));
        when(payoutRepository.existsByMedicalCaseId(anyLong())).thenReturn(false);

        List<SpecialistPayout> payouts = service.generatePayouts(TestData.finance());

        // €108 for Dr. Brown + €72 for Dr. Wilson = €180
        assertEquals(2, payouts.size());
        assertEquals(new BigDecimal("180.00"), SpecialistPaymentService.total(payouts));
    }

    @Test
    void generatePayouts_skipsCasesAlreadyPaidOut() {
        when(caseRepository.findAll()).thenReturn(List.of(TestData.completedApprovedDental()));
        when(payoutRepository.existsByMedicalCaseId(anyLong())).thenReturn(true);

        assertTrue(service.generatePayouts(TestData.finance()).isEmpty());
        verify(payoutRepository, never()).save(any());
    }

    @Test
    void updateRule_rejectsUserWhoIsNotFinanceOrAdmin() {
        assertThrows(UnauthorizedActionException.class,
                () -> service.updateRule(PaymentRuleType.PERCENTAGE, new BigDecimal("70"), TestData.dentist()));
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void updateRule_rejectsInvalidRateBeforeSavingAnything() {
        assertThrows(InvalidPaymentRuleException.class,
                () -> service.updateRule(PaymentRuleType.PERCENTAGE, new BigDecimal("150"), TestData.finance()));
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void currentRule_usesStoredConfiguration() {
        when(ruleRepository.findFirstByActiveTrue()).thenReturn(Optional.of(
                new PaymentRuleConfig(PaymentRuleType.FIXED_FEE, new BigDecimal("50"), true)));

        assertTrue(service.currentRule().describe().startsWith("Fixed fee"));
    }
}
