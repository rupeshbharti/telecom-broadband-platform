package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.Recharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface RechargeRepository extends JpaRepository<Recharge, Long>, JpaSpecificationExecutor<Recharge> {
    Optional<Recharge> findByPaymentRef(String paymentRef);
    Optional<Recharge> findByIdempotencyKeyAndCreatedAtAfter(String idempotencyKey, OffsetDateTime createdAfter);
    boolean existsByPlanId(Long planId);
}
