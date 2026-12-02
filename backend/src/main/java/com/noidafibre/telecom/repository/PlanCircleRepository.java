package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.PlanCircle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlanCircleRepository extends JpaRepository<PlanCircle, Long> {
    Optional<PlanCircle> findByCircleIdAndPlanId(Long circleId, Long planId);
    List<PlanCircle> findByPlanId(Long planId);

    @Query("SELECT pc FROM PlanCircle pc JOIN FETCH pc.circle c WHERE UPPER(c.code) = UPPER(:circleCode) AND pc.plan.id IN :planIds")
    List<PlanCircle> findByCircleCodeAndPlanIdIn(@Param("circleCode") String circleCode, @Param("planIds") List<Long> planIds);
}
