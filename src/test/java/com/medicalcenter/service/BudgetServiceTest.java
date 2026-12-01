package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.FinancialSummaryResponse;
import com.medicalcenter.exception.BudgetExceededException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.model.*;
import com.medicalcenter.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** Uses the Appendix E numbers: budget €500, actual €300, invoiced €300, paid €250. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BudgetServiceTest {

    @Mock BudgetRepository budgetRepository;
    @Mock InvoiceRepository invoiceRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock MedicalCaseRepository caseRepository;
    @Mock PatientRepository patientRepository;
    @Mock AuditService auditService;

    BudgetService service;
    Patient john;
    MedicalCase den;
    MedicalCase pod;

    @BeforeEach
    void setUp() {
        service = new BudgetService(budgetRepository, invoiceRepository, paymentRepository, caseRepository,
                patientRepository, new AccessControlService(), auditService, TestData.CLOCK);
        john = TestData.john();
        den = TestData.completedApprovedDental();
        pod = TestData.completedApprovedPodiatry();
        when(patientRepository.findByCode("PAT-0001")).thenReturn(Optional.of(john));
        when(caseRepository.findByPatientId(1L)).thenReturn(List.of(den, pod));
        budget("500.00");
        when(invoiceRepository.findByMedicalCasePatientId(1L)).thenReturn(List.of(
                new Invoice("INV-0001", den, new BigDecimal("180.00"), LocalDate.of(2026, 11, 24)),
                new Invoice("INV-0002", pod, new BigDecimal("120.00"), LocalDate.of(2026, 11, 24))));
        when(paymentRepository.findByPatientId(1L)).thenReturn(List.of(
                new Payment(john, new BigDecimal("250.00"), "Card", LocalDate.of(2026, 11, 25))));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(budgetRepository.save(any(Budget.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void budget(String amount) {
        when(budgetRepository.findByPatientId(1L)).thenReturn(Optional.of(new Budget(john, new BigDecimal(amount))));
    }

    @Test
    void summary_matchesAppendixE() {
        FinancialSummaryResponse summary = service.summary("PAT-0001", TestData.finance());

        assertEquals(new BigDecimal("340.00"), summary.totalEstimatedCost());
        assertEquals(new BigDecimal("300.00"), summary.totalActualCost());
        assertEquals(new BigDecimal("200.00"), summary.remainingBudget());
        assertEquals(new BigDecimal("250.00"), summary.totalPaid());
        assertEquals(new BigDecimal("50.00"), summary.outstandingBalance());
        assertFalse(summary.overBudget());
    }

    @Test
    void summary_costDifferenceIsActualMinusEstimate() {
        FinancialSummaryResponse summary = service.summary("PAT-0001", TestData.finance());

        BigDecimal denDifference = summary.cases().get(0).difference();
        assertEquals(0, new BigDecimal("-20").compareTo(denDifference));
    }

    @Test
    void summary_flagsPatientOverBudget() {
        budget("250.00");

        FinancialSummaryResponse summary = service.summary("PAT-0001", TestData.finance());

        assertTrue(summary.overBudget());
        assertEquals(new BigDecimal("-50.00"), summary.remainingBudget());
        assertNotNull(summary.warning());
    }

    @Test
    void ensureEstimateFits_throwsWhenEstimateIsOverRemainingBudget() {
        // €300 already committed of €500, so only €200 is left.
        assertThrows(BudgetExceededException.class,
                () -> service.ensureEstimateFits(john, null, new BigDecimal("250.00")));
    }

    @Test
    void ensureEstimateFits_allowsEstimateWithinBudget() {
        assertDoesNotThrow(() -> service.ensureEstimateFits(john, null, new BigDecimal("200.00")));
    }

    @Test
    void ensureEstimateFits_ignoresPatientsWithoutBudget() {
        when(budgetRepository.findByPatientId(1L)).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.ensureEstimateFits(john, null, new BigDecimal("9999.00")));
    }

    @Test
    void recordPayment_rejectsZeroAmount() {
        assertThrows(InvalidOperationException.class,
                () -> service.recordPayment("PAT-0001", BigDecimal.ZERO, "Card", TestData.finance()));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void recordPayment_rejectsAmountAboveOutstandingBalance() {
        assertThrows(InvalidOperationException.class,
                () -> service.recordPayment("PAT-0001", new BigDecimal("60.00"), "Card", TestData.finance()));
    }

    @Test
    void recordPayment_savesValidPaymentAndWritesAudit() {
        Payment payment = service.recordPayment("PAT-0001", new BigDecimal("50"), "Cash", TestData.receptionist());

        assertEquals(new BigDecimal("50.00"), payment.getAmount());
        verify(auditService).record(eq("Payment"), eq("PAT-0001"), eq("amount"), isNull(), eq(new BigDecimal("50.00")), any());
    }

    @Test
    void createInvoice_rejectsCaseWithoutActualCost() {
        MedicalCase open = TestData.openDentalCase();
        when(caseRepository.findByCode("DEN-002")).thenReturn(Optional.of(open));

        assertThrows(InvalidOperationException.class, () -> service.createInvoice("DEN-002", TestData.finance()));
    }

    @Test
    void setBudget_writesAuditEntryWithOldAndNewValue() {
        service.setBudget("PAT-0001", new BigDecimal("600"), TestData.finance());

        verify(auditService).record(eq("Budget"), eq("PAT-0001"), eq("amount"), eq(new BigDecimal("500.00")),
                eq(new BigDecimal("600.00")), any());
    }
}
