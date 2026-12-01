package com.medicalcenter;

import com.medicalcenter.model.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Shared fixtures based on the John Smith scenario. All data is invented. */
public final class TestData {

    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 10, 0);

    private TestData() {
    }

    public static UserAccount user(Long id, String username, Role role) {
        UserAccount u = new UserAccount(username, "{bcrypt}hash", username, role);
        u.setId(id);
        return u;
    }

    public static UserAccount receptionist() { return user(1L, "reception", Role.RECEPTIONIST); }
    public static UserAccount dentist() { return user(2L, "dr.brown", Role.DENTIST); }
    public static UserAccount podiatrist() { return user(3L, "dr.wilson", Role.PODIATRIST); }
    public static UserAccount finance() { return user(4L, "finance", Role.FINANCE); }
    public static UserAccount admin() { return user(5L, "admin", Role.ADMIN); }

    public static Specialist brown() {
        Specialist s = new Specialist("Dr. Michael Brown", SpecialtyType.DENTISTRY, dentist());
        s.setId(1L);
        return s;
    }

    public static Specialist wilson() {
        Specialist s = new Specialist("Dr. Sarah Wilson", SpecialtyType.PODIATRY, podiatrist());
        s.setId(2L);
        return s;
    }

    public static Patient john() {
        Patient p = new Patient("PAT-0001", "John", "Smith", LocalDate.of(1985, 5, 15), "+34 600 000 000",
                "john@example.com", "Madrid, Spain", "Jane Smith", null, LocalDate.of(2026, 11, 17));
        p.setId(1L);
        return p;
    }

    public static DentalRecord dentalRecord() {
        return new DentalRecord(LocalDate.of(2026, 11, 20), "Dental caries", "Restoration", "Two cavities",
                "X-ray; restoration", "Two procedures", "16, 17", true);
    }

    public static PodiatryRecord podiatryRecord() {
        return new PodiatryRecord(LocalDate.of(2026, 11, 22), "Plantar fasciitis", "Physical therapy", "Heel pain",
                "Therapy", "Three sessions", "Right foot", "Overpronation", "Normal");
    }

    public static MedicalCase dentalCase(String code, CaseStatus status, ApprovalStatus approval,
                                         String estimate, String actual) {
        MedicalCase c = new MedicalCase(code, john(), brown(), dentalRecord(), money(estimate));
        return finish(c, status, approval, actual);
    }

    public static MedicalCase podiatryCase(String code, CaseStatus status, ApprovalStatus approval,
                                           String estimate, String actual) {
        MedicalCase c = new MedicalCase(code, john(), wilson(), podiatryRecord(), money(estimate));
        return finish(c, status, approval, actual);
    }

    /** DEN-001 from the brief: estimated €200, actual €180, completed and approved. */
    public static MedicalCase completedApprovedDental() {
        return dentalCase("DEN-001", CaseStatus.COMPLETED, ApprovalStatus.APPROVED, "200", "180");
    }

    /** POD-001 from the brief: estimated €140, actual €120, completed and approved. */
    public static MedicalCase completedApprovedPodiatry() {
        return podiatryCase("POD-001", CaseStatus.COMPLETED, ApprovalStatus.APPROVED, "140", "120");
    }

    public static MedicalCase openDentalCase() {
        return dentalCase("DEN-002", CaseStatus.OPEN, ApprovalStatus.PENDING, "200", null);
    }

    public static Appointment appointment(Long id, String code, LocalDateTime start, int minutes,
                                          AppointmentStatus status) {
        Appointment a = new Appointment(code, john(), brown(), start, minutes, "Consultation", status);
        a.setId(id);
        return a;
    }

    public static BigDecimal money(String value) {
        return value == null ? null : new BigDecimal(value);
    }

    private static long nextCaseId = 100;

    private static MedicalCase finish(MedicalCase c, CaseStatus status, ApprovalStatus approval, String actual) {
        c.setStatus(status);
        c.setApproval(approval);
        c.setActualCost(money(actual));
        c.setId(nextCaseId++);
        return c;
    }
}
