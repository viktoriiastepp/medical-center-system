package com.medicalcenter.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** What the center owes a specialist for one eligible case (Appendix F). */
@Entity
public class SpecialistPayout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Specialist specialist;

    @OneToOne(optional = false)
    @JoinColumn(unique = true)
    private MedicalCase medicalCase;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal eligibleAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    private String ruleDescription;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status = PaymentStatus.PENDING;

    private LocalDate calculatedOn;

    protected SpecialistPayout() {
    }

    public SpecialistPayout(Specialist specialist, MedicalCase medicalCase, BigDecimal eligibleAmount,
                            BigDecimal amount, String ruleDescription, LocalDate calculatedOn) {
        this.specialist = specialist;
        this.medicalCase = medicalCase;
        this.eligibleAmount = eligibleAmount;
        this.amount = amount;
        this.ruleDescription = ruleDescription;
        this.calculatedOn = calculatedOn;
    }

    public Long getId() { return id; }
    public Specialist getSpecialist() { return specialist; }
    public MedicalCase getMedicalCase() { return medicalCase; }
    public BigDecimal getEligibleAmount() { return eligibleAmount; }
    public BigDecimal getAmount() { return amount; }
    public String getRuleDescription() { return ruleDescription; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public LocalDate getCalculatedOn() { return calculatedOn; }
}
