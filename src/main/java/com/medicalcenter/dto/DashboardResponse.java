package com.medicalcenter.dto;

import java.math.BigDecimal;
import java.util.List;

/** Administration dashboard (Appendix H). */
public record DashboardResponse(long registeredPatients, long todaysAppointments, long activeCases,
                                BigDecimal outstandingPayments, List<AppointmentResponse> todaysSchedule) {
}
