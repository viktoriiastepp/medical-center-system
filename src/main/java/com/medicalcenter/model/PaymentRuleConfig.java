package com.medicalcenter.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** The stored, configurable specialist payment rule. Only one is active at a time. */
@Entity
public class PaymentRuleConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentRuleType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal ruleValue;

    private boolean active;

    protected PaymentRuleConfig() {
    }

    public PaymentRuleConfig(PaymentRuleType type, BigDecimal ruleValue, boolean active) {
        this.type = type;
        this.ruleValue = ruleValue;
        this.active = active;
    }

    public Long getId() { return id; }
    public PaymentRuleType getType() { return type; }
    public BigDecimal getRuleValue() { return ruleValue; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
