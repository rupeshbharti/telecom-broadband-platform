package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.PlanChange;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanChangeRepository extends JpaRepository<PlanChange, Long> {
    Page<PlanChange> findBySubscriberIdOrderByChangedAtDesc(Long subscriberId, Pageable pageable);
}
