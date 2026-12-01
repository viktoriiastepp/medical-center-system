package com.medicalcenter.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** One treatment case: one patient, one specialty, one responsible specialist. */
@Entity
public class MedicalCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(optional = false)
    private Patient patient;

    @ManyToOne(optional = false)
    private Specialist specialist;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpecialtyType specialty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseStatus status = CaseStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalStatus approval = ApprovalStatus.PENDING;

    @Column(precision = 12, scale = 2)
    private BigDecimal estimatedCost;

    @Column(precision = 12, scale = 2)
    private BigDecimal actualCost;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    private ClinicalRecord clinicalRecord;

    @Version
    private Long version;

    protected MedicalCase() {
    }

    public MedicalCase(String code, Patient patient, Specialist specialist, ClinicalRecord clinicalRecord,
                       BigDecimal estimatedCost) {
        this.code = code;
        this.patient = patient;
        this.specialist = specialist;
        this.clinicalRecord = clinicalRecord;
        this.specialty = clinicalRecord.getSpecialty();
        this.estimatedCost = estimatedCost;
    }

    /** Only cases that are both completed and approved can be paid to the specialist. */
    public boolean isEligibleForPayment() {
        return status == CaseStatus.COMPLETED && approval == ApprovalStatus.APPROVED && actualCost != null;
    }

    /** The cost that counts against the budget: the actual cost once known, otherwise the estimate. */
    public BigDecimal committedCost() {
        if (status == CaseStatus.CANCELLED) {
            return BigDecimal.ZERO;
        }
        if (actualCost != null) {
            return actualCost;
        }
        return estimatedCost == null ? BigDecimal.ZERO : estimatedCost;
    }

    /** Actual minus estimate, for the cost audit (Appendix F). Null until the actual cost is known. */
    public BigDecimal costDifference() {
        if (actualCost == null || estimatedCost == null) {
            return null;
        }
        return actualCost.subtract(estimatedCost);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public Patient getPatient() { return patient; }
    public Specialist getSpecialist() { return specialist; }
    public SpecialtyType getSpecialty() { return specialty; }
    public CaseStatus getStatus() { return status; }
    public void setStatus(CaseStatus status) { this.status = status; }
    public ApprovalStatus getApproval() { return approval; }
    public void setApproval(ApprovalStatus approval) { this.approval = approval; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public BigDecimal getActualCost() { return actualCost; }
    public void setActualCost(BigDecimal actualCost) { this.actualCost = actualCost; }
    public ClinicalRecord getClinicalRecord() { return clinicalRecord; }
}
