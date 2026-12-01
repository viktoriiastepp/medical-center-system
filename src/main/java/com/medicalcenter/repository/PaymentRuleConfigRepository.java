package com.medicalcenter.repository;

import com.medicalcenter.model.PaymentRuleConfig;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRuleConfigRepository extends JpaRepository<PaymentRuleConfig, Long> {

    Optional<PaymentRuleConfig> findFirstByActiveTrue();
}
