package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface PlanRepository extends JpaRepository<Plan, Long>, JpaSpecificationExecutor<Plan> {
    Optional<Plan> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Plan> findByIdIn(List<Long> ids);
}
