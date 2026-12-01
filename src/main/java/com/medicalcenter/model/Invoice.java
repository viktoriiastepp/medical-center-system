package com.medicalcenter.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** What the patient is charged for one case. */
@Entity
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(optional = false)
    private MedicalCase medicalCase;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    private LocalDate issuedOn;

    protected Invoice() {
    }

    public Invoice(String code, MedicalCase medicalCase, BigDecimal amount, LocalDate issuedOn) {
        this.code = code;
        this.medicalCase = medicalCase;
        this.amount = amount;
        this.issuedOn = issuedOn;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public MedicalCase getMedicalCase() { return medicalCase; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getIssuedOn() { return issuedOn; }
}
