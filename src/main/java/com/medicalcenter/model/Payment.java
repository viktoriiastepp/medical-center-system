package com.medicalcenter.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Money received from a patient. */
@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Patient patient;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    private String method;
    private LocalDate paidOn;

    protected Payment() {
    }

    public Payment(Patient patient, BigDecimal amount, String method, LocalDate paidOn) {
        this.patient = patient;
        this.amount = amount;
        this.method = method;
        this.paidOn = paidOn;
    }

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public BigDecimal getAmount() { return amount; }
    public String getMethod() { return method; }
    public LocalDate getPaidOn() { return paidOn; }
}
