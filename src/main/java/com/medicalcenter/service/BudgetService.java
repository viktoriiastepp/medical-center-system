package com.medicalcenter.service;

import com.medicalcenter.dto.FinancialSummaryResponse;
import com.medicalcenter.dto.FinancialSummaryResponse.CaseCostLine;
import com.medicalcenter.exception.BudgetExceededException;
import com.medicalcenter.exception.CaseNotFoundException;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.PatientNotFoundException;
import com.medicalcenter.model.Budget;
import com.medicalcenter.model.Invoice;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.Patient;
import com.medicalcenter.model.Payment;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.BudgetRepository;
import com.medicalcenter.repository.InvoiceRepository;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Budget, invoices and payments are three separate things (Appendix E):
 * remaining budget = budget - actual costs; outstanding balance = invoiced - paid.
 */
@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final MedicalCaseRepository caseRepository;
    private final PatientRepository patientRepository;
    private final AccessControlService access;
    private final AuditService auditService;
    private final Clock clock;

    public BudgetService(BudgetRepository budgetRepository, InvoiceRepository invoiceRepository,
                         PaymentRepository paymentRepository, MedicalCaseRepository caseRepository,
                         PatientRepository patientRepository, AccessControlService access,
                         AuditService auditService, Clock clock) {
        this.budgetRepository = budgetRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.caseRepository = caseRepository;
        this.patientRepository = patientRepository;
        this.access = access;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public Budget setBudget(String patientCode, BigDecimal amount, UserAccount actor) {
        access.requireRole(actor, "set patient budgets", Role.FINANCE, Role.ADMIN);
        BigDecimal value = Money.requirePositive(amount, "Budget");
        Patient patient = patient(patientCode);
        Optional<Budget> existing = budgetRepository.findByPatientId(patient.getId());
        BigDecimal old = existing.map(Budget::getAmount).orElse(null);
        Budget budget = existing.orElseGet(() -> new Budget(patient, value));
        budget.setAmount(value);
        Budget saved = budgetRepository.save(budget);
        auditService.record("Budget", patientCode, "amount", old, value, actor);
        return saved;
    }

    /**
     * Rejects a proposed estimate if, together with the patient's other cases, it goes over the budget.
     * Patients without a budget are not limited.
     */
    @Transactional(readOnly = true)
    public void ensureEstimateFits(Patient patient, MedicalCase caseBeingChanged, BigDecimal newEstimate) {
        Optional<Budget> budget = budgetRepository.findByPatientId(patient.getId());
        if (budget.isEmpty()) {
            return;
        }
        BigDecimal committedElsewhere = caseRepository.findByPatientId(patient.getId()).stream()
                .filter(c -> caseBeingChanged == null || !c.getCode().equals(caseBeingChanged.getCode()))
                .map(MedicalCase::committedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal available = budget.get().getAmount().subtract(committedElsewhere);
        if (newEstimate.compareTo(available) > 0) {
            throw new BudgetExceededException("Estimated cost " + Money.format(newEstimate)
                    + " exceeds the patient's remaining budget of " + Money.format(available));
        }
    }

    /** True when the patient's actual costs are above their budget. Used to warn, not to block. */
    @Transactional(readOnly = true)
    public boolean isOverBudget(Patient patient) {
        return budgetRepository.findByPatientId(patient.getId())
                .map(b -> totalActual(caseRepository.findByPatientId(patient.getId())).compareTo(b.getAmount()) > 0)
                .orElse(false);
    }

    @Transactional
    public Invoice createInvoice(String caseCode, UserAccount actor) {
        access.requireRole(actor, "issue invoices", Role.FINANCE);
        MedicalCase medicalCase = caseRepository.findByCode(caseCode)
                .orElseThrow(() -> new CaseNotFoundException(caseCode));
        if (medicalCase.getActualCost() == null) {
            throw new InvalidOperationException("Case " + caseCode + " has no actual cost yet, so it cannot be invoiced");
        }
        if (invoiceRepository.existsByMedicalCaseId(medicalCase.getId())) {
            throw new DuplicateResourceException("Case " + caseCode + " has already been invoiced");
        }
        String code = String.format("INV-%04d", invoiceRepository.count() + 1);
        Invoice invoice = new Invoice(code, medicalCase, medicalCase.getActualCost(), LocalDate.now(clock));
        Invoice saved = invoiceRepository.save(invoice);
        auditService.record("Invoice", code, "amount", null, saved.getAmount(), actor);
        return saved;
    }

    @Transactional
    public Payment recordPayment(String patientCode, BigDecimal amount, String method, UserAccount actor) {
        access.requireRole(actor, "record payments", Role.FINANCE, Role.RECEPTIONIST);
        BigDecimal value = Money.requirePositive(amount, "Payment amount");
        Patient patient = patient(patientCode);
        BigDecimal outstanding = totalInvoiced(patient).subtract(totalPaid(patient));
        if (value.compareTo(outstanding) > 0) {
            throw new InvalidOperationException("Payment of " + Money.format(value)
                    + " is more than the outstanding balance of " + Money.format(outstanding));
        }
        Payment payment = paymentRepository.save(new Payment(patient, value, method, LocalDate.now(clock)));
        auditService.record("Payment", patientCode, "amount", null, value, actor);
        return payment;
    }

    @Transactional(readOnly = true)
    public FinancialSummaryResponse summary(String patientCode, UserAccount actor) {
        access.requireRole(actor, "view financial summaries", Role.FINANCE, Role.RECEPTIONIST, Role.ADMIN);
        Patient patient = patient(patientCode);
        List<MedicalCase> cases = caseRepository.findByPatientId(patient.getId());
        BigDecimal budget = budgetRepository.findByPatientId(patient.getId()).map(Budget::getAmount).orElse(null);
        BigDecimal totalEstimated = cases.stream()
                .map(c -> c.getEstimatedCost() == null ? BigDecimal.ZERO : c.getEstimatedCost())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalActual = totalActual(cases);
        BigDecimal invoiced = totalInvoiced(patient);
        BigDecimal paid = totalPaid(patient);
        BigDecimal remaining = budget == null ? null : Money.scale(budget.subtract(totalActual));
        boolean overBudget = remaining != null && remaining.signum() < 0;
        List<CaseCostLine> lines = cases.stream().map(CaseCostLine::from).toList();
        return new FinancialSummaryResponse(patient.getCode(), patient.getFullName(),
                budget == null ? null : Money.scale(budget), Money.scale(totalEstimated), Money.scale(totalActual),
                remaining, Money.scale(invoiced), Money.scale(paid), Money.scale(invoiced.subtract(paid)),
                overBudget, overBudget ? "Actual costs exceed the patient's budget" : null, lines);
    }

    private BigDecimal totalActual(List<MedicalCase> cases) {
        return cases.stream()
                .filter(c -> c.getActualCost() != null)
                .map(MedicalCase::getActualCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalInvoiced(Patient patient) {
        return invoiceRepository.findByMedicalCasePatientId(patient.getId()).stream()
                .map(Invoice::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalPaid(Patient patient) {
        return paymentRepository.findByPatientId(patient.getId()).stream()
                .map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Patient patient(String code) {
        return patientRepository.findByCode(code).orElseThrow(() -> new PatientNotFoundException(code));
    }
}
