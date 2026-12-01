package com.medicalcenter.controller;

import com.medicalcenter.dto.PaymentRuleRequest;
import com.medicalcenter.dto.PaymentRuleResponse;
import com.medicalcenter.dto.PayoutReportResponse;
import com.medicalcenter.dto.PayoutResponse;
import com.medicalcenter.model.SpecialistPayout;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.Money;
import com.medicalcenter.service.SpecialistPaymentService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Specialist payment rule, payout calculation and the payment worksheet (Appendix F). */
@RestController
@RequestMapping("/api/specialist-payments")
public class SpecialistPaymentController {

    private final SpecialistPaymentService paymentService;
    private final CurrentUserService currentUser;

    public SpecialistPaymentController(SpecialistPaymentService paymentService, CurrentUserService currentUser) {
        this.paymentService = paymentService;
        this.currentUser = currentUser;
    }

    @GetMapping("/rule")
    public PaymentRuleResponse rule() {
        return new PaymentRuleResponse(paymentService.currentRule().describe());
    }

    @PutMapping("/rule")
    public PaymentRuleResponse updateRule(@Valid @RequestBody PaymentRuleRequest request) {
        return new PaymentRuleResponse(paymentService.updateRule(request.type(), request.value(),
                currentUser.current()).describe());
    }

    @PostMapping("/calculate")
    public PayoutReportResponse calculate() {
        return report(paymentService.generatePayouts(currentUser.current()));
    }

    @GetMapping
    public PayoutReportResponse list() {
        return report(paymentService.listPayouts(currentUser.current()));
    }

    @PostMapping("/{id}/pay")
    public PayoutResponse markPaid(@PathVariable("id") Long id) {
        return PayoutResponse.from(paymentService.markPaid(id, currentUser.current()));
    }

    private PayoutReportResponse report(List<SpecialistPayout> payouts) {
        BigDecimal eligible = payouts.stream().map(SpecialistPayout::getEligibleAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PayoutReportResponse(payouts.stream().map(PayoutResponse::from).toList(), Money.scale(eligible),
                SpecialistPaymentService.total(payouts));
    }
}
