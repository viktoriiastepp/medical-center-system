package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.DashboardResponse;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.AppointmentStatus;
import com.medicalcenter.model.Invoice;
import com.medicalcenter.model.Payment;
import com.medicalcenter.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServiceTest {

    @Mock PatientRepository patientRepository;
    @Mock AppointmentService appointmentService;
    @Mock MedicalCaseRepository caseRepository;
    @Mock InvoiceRepository invoiceRepository;
    @Mock PaymentRepository paymentRepository;

    DashboardService service;

    @BeforeEach
    void setUp() {
        service = new DashboardService(patientRepository, appointmentService, caseRepository, invoiceRepository,
                paymentRepository, new AccessControlService(), TestData.CLOCK);
    }

    @Test
    void dashboard_showsCountsAndOutstandingPayments() {
        when(patientRepository.count()).thenReturn(3L);
        when(appointmentService.forDay(LocalDate.of(2026, 11, 30))).thenReturn(List.of(
                TestData.appointment(1L, "APT-1003", TestData.NOW, 30, AppointmentStatus.CONFIRMED)));
        when(caseRepository.countByStatusIn(anyCollection())).thenReturn(1L);
        when(invoiceRepository.findAll()).thenReturn(List.of(
                new Invoice("INV-0001", TestData.completedApprovedDental(), new BigDecimal("180.00"), LocalDate.of(2026, 11, 24)),
                new Invoice("INV-0002", TestData.completedApprovedPodiatry(), new BigDecimal("120.00"), LocalDate.of(2026, 11, 24))));
        when(paymentRepository.findAll()).thenReturn(List.of(
                new Payment(TestData.john(), new BigDecimal("250.00"), "Card", LocalDate.of(2026, 11, 25))));

        DashboardResponse dashboard = service.dashboard(TestData.receptionist());

        assertEquals(3, dashboard.registeredPatients());
        assertEquals(1, dashboard.todaysAppointments());
        assertEquals(1, dashboard.activeCases());
        assertEquals(new BigDecimal("50.00"), dashboard.outstandingPayments());
    }

    @Test
    void dashboard_isNotAvailableToSpecialists() {
        assertThrows(UnauthorizedActionException.class, () -> service.dashboard(TestData.dentist()));
    }
}
