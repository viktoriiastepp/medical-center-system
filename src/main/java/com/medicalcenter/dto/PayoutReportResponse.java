package com.medicalcenter.dto;

import java.math.BigDecimal;
import java.util.List;

public record PayoutReportResponse(List<PayoutResponse> payouts, BigDecimal totalEligible, BigDecimal totalPayment) {
}
