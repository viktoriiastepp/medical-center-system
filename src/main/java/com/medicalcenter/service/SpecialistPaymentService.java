package com.medicalcenter.service;

import com.medicalcenter.exception.CaseNotEligibleException;
import com.medicalcenter.exception.CaseNotFoundException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.ResourceNotFoundException;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.PaymentRuleConfig;
import com.medicalcenter.model.PaymentRuleType;
import com.medicalcenter.model.PaymentStatus;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.SpecialistPayout;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.PaymentRuleConfigRepository;
import com.medicalcenter.repository.SpecialistPayoutRepository;
import com.medicalcenter.service.payment.PaymentRule;
import com.medicalcenter.service.payment.PaymentRules;
import com.medicalcenter.service.payment.PercentageRule;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Specialist payments (Appendix F): a configurable rule applied only to completed and approved cases. */
@Service
public class SpecialistPaymentService {

    private static final PaymentRule DEFAULT_RULE = new PercentageRule(60);

    private final MedicalCaseRepository caseRepository;
    private final PaymentRuleConfigRepository ruleRepository;
    private final SpecialistPayoutRepository payoutRepository;
    private final AccessControlService access;
    private final AuditService auditService;
    private final Clock clock;

    public SpecialistPaymentService(MedicalCaseRepository caseRepository, PaymentRuleConfigRepository ruleRepository,
                                    SpecialistPayoutRepository payoutRepository, AccessControlService access,
                                    AuditService auditService, Clock clock) {
        this.caseRepository = caseRepository;
        this.ruleRepository = ruleRepository;
        this.payoutRepository = payoutRepository;
        this.access = access;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public BigDecimal calculatePayment(String caseCode, PaymentRule rule) {
        MedicalCase medicalCase = caseRepository.findByCode(caseCode)
                .orElseThrow(() -> new CaseNotFoundException(caseCode));
        requireEligible(medicalCase);
        return rule.calculate(medicalCase.getActualCost());
    }

    @Transactional(readOnly = true)
    public PaymentRule currentRule() {
        return ruleRepository.findFirstByActiveTrue()
                .map(c -> PaymentRules.of(c.getType(), c.getRuleValue()))
                .orElse(DEFAULT_RULE);
    }

    /** Replaces the active rule. The value is validated by building the rule first. */
    @Transactional
    public PaymentRule updateRule(PaymentRuleType type, BigDecimal value, UserAccount actor) {
        access.requireRole(actor, "configure payment rules", Role.FINANCE, Role.ADMIN);
        PaymentRule newRule = PaymentRules.of(type, value);
        String old = currentRule().describe();
        ruleRepository.findFirstByActiveTrue().ifPresent(c -> {
            c.setActive(false);
            ruleRepository.save(c);
        });
        ruleRepository.save(new PaymentRuleConfig(type, value, true));
        auditService.record("PaymentRule", "active", "rule", old, newRule.describe(), actor);
        return newRule;
    }

    /** Creates a payout for every eligible case that has not been paid out yet. */
    @Transactional
    public List<SpecialistPayout> generatePayouts(UserAccount actor) {
        access.requireRole(actor, "calculate specialist payments", Role.FINANCE);
        PaymentRule rule = currentRule();
        List<SpecialistPayout> created = new ArrayList<>();
        for (MedicalCase medicalCase : caseRepository.findAll()) {
            if (medicalCase.isEligibleForPayment() && !payoutRepository.existsByMedicalCaseId(medicalCase.getId())) {
                SpecialistPayout payout = new SpecialistPayout(medicalCase.getSpecialist(), medicalCase,
                        medicalCase.getActualCost(), rule.calculate(medicalCase.getActualCost()), rule.describe(),
                        LocalDate.now(clock));
                created.add(payoutRepository.save(payout));
                auditService.record("SpecialistPayout", medicalCase.getCode(), "amount", null, payout.getAmount(), actor);
            }
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<SpecialistPayout> listPayouts(UserAccount actor) {
        access.requireRole(actor, "view specialist payments", Role.FINANCE, Role.ADMIN);
        return payoutRepository.findAll();
    }

    @Transactional
    public SpecialistPayout markPaid(Long payoutId, UserAccount actor) {
        access.requireRole(actor, "pay specialists", Role.FINANCE);
        SpecialistPayout payout = payoutRepository.findById(payoutId)
                .orElseThrow(() -> new ResourceNotFoundException("No payout found with ID " + payoutId));
        if (payout.getStatus() == PaymentStatus.PAID) {
            throw new InvalidOperationException("Payout " + payoutId + " is already paid");
        }
        payout.setStatus(PaymentStatus.PAID);
        auditService.record("SpecialistPayout", payout.getMedicalCase().getCode(), "status",
                PaymentStatus.PENDING, PaymentStatus.PAID, actor);
        return payoutRepository.save(payout);
    }

    public static BigDecimal total(List<SpecialistPayout> payouts) {
        return Money.scale(payouts.stream().map(SpecialistPayout::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private void requireEligible(MedicalCase medicalCase) {
        if (!medicalCase.isEligibleForPayment()) {
            throw new CaseNotEligibleException("Case " + medicalCase.getCode() + " is " + medicalCase.getStatus()
                    + " / " + medicalCase.getApproval() + ". Only COMPLETED and APPROVED cases can be paid.");
        }
    }
}
