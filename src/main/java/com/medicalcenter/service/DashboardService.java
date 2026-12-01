package com.medicalcenter.service;

import com.medicalcenter.dto.AppointmentResponse;
import com.medicalcenter.dto.DashboardResponse;
import com.medicalcenter.model.CaseStatus;
import com.medicalcenter.model.Invoice;
import com.medicalcenter.model.Payment;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.InvoiceRepository;
import com.medicalcenter.repository.MedicalCaseRepository;
import com.medicalcenter.repository.PatientRepository;
import com.medicalcenter.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Administration dashboard figures (Appendix H). */
@Service
public class DashboardService {

    private final PatientRepository patientRepository;
    private final AppointmentService appointmentService;
    private final MedicalCaseRepository caseRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final AccessControlService access;
    private final Clock clock;

    public DashboardService(PatientRepository patientRepository, AppointmentService appointmentService,
                            MedicalCaseRepository caseRepository, InvoiceRepository invoiceRepository,
                            PaymentRepository paymentRepository, AccessControlService access, Clock clock) {
        this.patientRepository = patientRepository;
        this.appointmentService = appointmentService;
        this.caseRepository = caseRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(UserAccount actor) {
        access.requireRole(actor, "view the dashboard", Role.RECEPTIONIST, Role.FINANCE, Role.ADMIN);
        List<AppointmentResponse> today = appointmentService.forDay(LocalDate.now(clock)).stream()
                .map(AppointmentResponse::from).toList();
        BigDecimal invoiced = invoiceRepository.findAll().stream().map(Invoice::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paid = paymentRepository.findAll().stream().map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long activeCases = caseRepository.countByStatusIn(EnumSet.of(CaseStatus.OPEN, CaseStatus.IN_TREATMENT));
        return new DashboardResponse(patientRepository.count(), today.size(), activeCases,
                Money.scale(invoiced.subtract(paid)), today);
    }
}
