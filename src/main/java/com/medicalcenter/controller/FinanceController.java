package com.medicalcenter.controller;

import com.medicalcenter.dto.AmountRequest;
import com.medicalcenter.dto.BudgetResponse;
import com.medicalcenter.dto.FinancialSummaryResponse;
import com.medicalcenter.dto.InvoiceResponse;
import com.medicalcenter.dto.PaymentRequest;
import com.medicalcenter.dto.PaymentResponse;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Budgets, invoices, payments and the patient financial summary. */
@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final BudgetService budgetService;
    private final CurrentUserService currentUser;

    public FinanceController(BudgetService budgetService, CurrentUserService currentUser) {
        this.budgetService = budgetService;
        this.currentUser = currentUser;
    }

    @GetMapping("/patients/{code}/summary")
    public FinancialSummaryResponse summary(@PathVariable("code") String code) {
        return budgetService.summary(code, currentUser.current());
    }

    @PutMapping("/patients/{code}/budget")
    public BudgetResponse setBudget(@PathVariable("code") String code, @Valid @RequestBody AmountRequest request) {
        return BudgetResponse.from(budgetService.setBudget(code, request.amount(), currentUser.current()));
    }

    @PostMapping("/patients/{code}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse recordPayment(@PathVariable("code") String code, @Valid @RequestBody PaymentRequest request) {
        return PaymentResponse.from(budgetService.recordPayment(code, request.amount(), request.method(),
                currentUser.current()));
    }

    @PostMapping("/cases/{caseCode}/invoice")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse invoice(@PathVariable("caseCode") String caseCode) {
        return InvoiceResponse.from(budgetService.createInvoice(caseCode, currentUser.current()));
    }
}
