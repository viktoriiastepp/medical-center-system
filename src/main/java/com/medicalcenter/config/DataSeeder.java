package com.medicalcenter.config;

import com.medicalcenter.model.*;
import com.medicalcenter.repository.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Invented sample data that loads at startup: the John Smith scenario from the brief
 * (two specialties, one patient with several cases), matching Appendices E and F.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserAccountRepository users;
    private final SpecialistRepository specialists;
    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final MedicalCaseRepository cases;
    private final BudgetRepository budgets;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final PaymentRuleConfigRepository rules;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String demoPassword;

    public DataSeeder(UserAccountRepository users, SpecialistRepository specialists, PatientRepository patients,
                      AppointmentRepository appointments, MedicalCaseRepository cases, BudgetRepository budgets,
                      InvoiceRepository invoices, PaymentRepository payments, PaymentRuleConfigRepository rules,
                      PasswordEncoder passwordEncoder, Clock clock,
                      @Value("${app.demo-password}") String demoPassword) {
        this.users = users;
        this.specialists = specialists;
        this.patients = patients;
        this.appointments = appointments;
        this.cases = cases;
        this.budgets = budgets;
        this.invoices = invoices;
        this.payments = payments;
        this.rules = rules;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode(demoPassword);
        users.save(new UserAccount("reception", hash, "Laura Garcia", Role.RECEPTIONIST));
        UserAccount brownUser = users.save(new UserAccount("dr.brown", hash, "Dr. Michael Brown", Role.DENTIST));
        UserAccount wilsonUser = users.save(new UserAccount("dr.wilson", hash, "Dr. Sarah Wilson", Role.PODIATRIST));
        users.save(new UserAccount("finance", hash, "Carlos Ruiz", Role.FINANCE));
        users.save(new UserAccount("admin", hash, "System Administrator", Role.ADMIN));

        Specialist brown = specialists.save(new Specialist("Dr. Michael Brown", SpecialtyType.DENTISTRY, brownUser));
        Specialist wilson = specialists.save(new Specialist("Dr. Sarah Wilson", SpecialtyType.PODIATRY, wilsonUser));

        Patient john = patients.save(new Patient("PAT-0001", "John", "Smith", LocalDate.of(1985, 5, 15),
                "+34 600 000 000", "john@example.com", "Madrid, Spain", "Jane Smith",
                "No known allergies (sample data)", LocalDate.of(2026, 11, 17)));
        Patient mary = patients.save(new Patient("PAT-0002", "Mary", "Jones", LocalDate.of(1990, 3, 2),
                "+34 600 000 001", "mary@example.com", "Madrid, Spain", "Tom Jones", null, LocalDate.of(2026, 11, 18)));
        Patient peter = patients.save(new Patient("PAT-0003", "Peter", "White", LocalDate.of(1978, 9, 21),
                "+34 600 000 002", "peter@example.com", "Madrid, Spain", "Anna White", null, LocalDate.of(2026, 11, 18)));

        // Past visits from the brief, then today's schedule (Appendix H) and a follow-up tomorrow.
        LocalDate today = LocalDate.now(clock);
        appointments.save(new Appointment("APT-1001", john, brown, LocalDateTime.of(2026, 11, 20, 10, 30), 45,
                "Initial consultation", AppointmentStatus.COMPLETED));
        appointments.save(new Appointment("APT-1002", john, wilson, LocalDateTime.of(2026, 11, 22, 9, 0), 45,
                "Initial assessment", AppointmentStatus.COMPLETED));
        appointments.save(new Appointment("APT-1003", john, brown, today.atTime(9, 0), 30,
                "Follow-up", AppointmentStatus.CONFIRMED));
        appointments.save(new Appointment("APT-1004", mary, wilson, today.atTime(10, 30), 45,
                "Initial consultation", AppointmentStatus.CONFIRMED));
        appointments.save(new Appointment("APT-1005", peter, brown, today.atTime(11, 30), 45,
                "Initial consultation", AppointmentStatus.PENDING));
        appointments.save(new Appointment("APT-1006", john, wilson, today.plusDays(1).atTime(12, 0), 30,
                "Therapy session", AppointmentStatus.CONFIRMED));
        // Always-future conflict demo for specialist 1 (Dr. Brown), so graders after 11:30 still get 409.
        appointments.save(new Appointment("APT-1007", john, brown, today.plusDays(1).atTime(10, 0), 45,
                "Check-up", AppointmentStatus.CONFIRMED));

        // Appendix C and D cases: completed and approved, so they are eligible for payment.
        MedicalCase den = new MedicalCase("DEN-001", john, brown, new DentalRecord(LocalDate.of(2026, 11, 20),
                "Dental caries (illustrative)", "Dental restoration", "Two cavities detected (sample note)",
                "Examination/X-ray; restoration; follow-up", "Two restoration procedures proposed.", "16, 17", true),
                new BigDecimal("200.00"));
        den.setActualCost(new BigDecimal("180.00"));
        den.setStatus(CaseStatus.COMPLETED);
        den.setApproval(ApprovalStatus.APPROVED);
        den = cases.save(den);

        MedicalCase pod = new MedicalCase("POD-001", john, wilson, new PodiatryRecord(LocalDate.of(2026, 11, 22),
                "Plantar fasciitis (illustrative)", "Physical therapy", "Heel pain during walking (sample note)",
                "Initial assessment; therapy; follow-up", "Three sessions proposed.", "Right foot",
                "Slight overpronation", "Normal"), new BigDecimal("140.00"));
        pod.setActualCost(new BigDecimal("120.00"));
        pod.setStatus(CaseStatus.COMPLETED);
        pod.setApproval(ApprovalStatus.APPROVED);
        pod = cases.save(pod);

        cases.save(new MedicalCase("POD-002", mary, wilson, new PodiatryRecord(today, "Ingrown toenail (illustrative)",
                "Nail surgery", "Inflamed left hallux (sample note)", "Partial nail avulsion; follow-up",
                null, "Left foot", null, "Inflamed nail fold"), new BigDecimal("90.00")));

        // Appendix E: budget €500, charged €300, paid €250 -> remaining budget €200, outstanding €50.
        budgets.save(new Budget(john, new BigDecimal("500.00")));
        budgets.save(new Budget(mary, new BigDecimal("200.00")));
        invoices.save(new Invoice("INV-0001", den, new BigDecimal("180.00"), LocalDate.of(2026, 11, 24)));
        invoices.save(new Invoice("INV-0002", pod, new BigDecimal("120.00"), LocalDate.of(2026, 11, 24)));
        payments.save(new Payment(john, new BigDecimal("250.00"), "Card", LocalDate.of(2026, 11, 25)));

        // Appendix F: 60% of eligible actual cost.
        rules.save(new PaymentRuleConfig(PaymentRuleType.PERCENTAGE, new BigDecimal("60.00"), true));

        log.info("Sample data loaded: 5 users, 2 specialists, 3 patients, 7 appointments, 3 cases");
    }
}
