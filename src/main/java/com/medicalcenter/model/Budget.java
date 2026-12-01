package com.medicalcenter.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** The amount a patient has allocated for treatment. Separate from invoices and payments (Appendix E). */
@Entity
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(unique = true)
    private Patient patient;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    protected Budget() {
    }

    public Budget(Patient patient, BigDecimal amount) {
        this.patient = patient;
        this.amount = amount;
    }

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
