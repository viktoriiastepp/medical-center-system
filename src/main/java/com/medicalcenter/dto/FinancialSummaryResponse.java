package com.medicalcenter.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.medicalcenter.model.ApprovalStatus;
import com.medicalcenter.model.CaseStatus;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.SpecialtyType;
import java.math.BigDecimal;
import java.util.List;

/** Patient budget and financial summary (Appendix E). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FinancialSummaryResponse(
        String patientCode, String patientName, BigDecimal budget, BigDecimal totalEstimatedCost,
        BigDecimal totalActualCost, BigDecimal remainingBudget, BigDecimal totalInvoiced, BigDecimal totalPaid,
        BigDecimal outstandingBalance, boolean overBudget, String warning, List<CaseCostLine> cases) {

    public record CaseCostLine(String caseCode, SpecialtyType specialty, BigDecimal estimatedCost,
                               BigDecimal actualCost, BigDecimal difference, CaseStatus status,
                               ApprovalStatus approval) {

        public static CaseCostLine from(MedicalCase c) {
            return new CaseCostLine(c.getCode(), c.getSpecialty(), c.getEstimatedCost(), c.getActualCost(),
                    c.costDifference(), c.getStatus(), c.getApproval());
        }
    }
}
