package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.dto.RechargeDto;
import com.noidafibre.telecom.entity.*;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.importer.CircleInferenceNormalizer;
import com.noidafibre.telecom.mapper.RechargeMapper;
import com.noidafibre.telecom.repository.PlanChangeRepository;
import com.noidafibre.telecom.repository.PlanCircleRepository;
import com.noidafibre.telecom.repository.RechargeRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RechargeService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "createdAt", "amount", "status");

    private final RechargeRepository rechargeRepository;
    private final PlanCircleRepository planCircleRepository;
    private final PlanChangeRepository planChangeRepository;
    private final SubscriberService subscriberService;
    private final PlanService planService;
    private final CircleInferenceNormalizer circleNormalizer;
    private final RechargeMapper rechargeMapper;
    private final AuditService auditService;

    @Transactional
    public RechargeDto initiateRecharge(RechargeDto.CreateRequest req, String idempotencyKey, String actor) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessValidationException("Idempotency-Key header is required");
        }

        // Check 5-minute idempotency window
        OffsetDateTime windowStart = OffsetDateTime.now().minusMinutes(5);
        Optional<Recharge> existing = rechargeRepository.findByIdempotencyKeyAndCreatedAtAfter(idempotencyKey, windowStart);
        if (existing.isPresent()) {
            return rechargeMapper.toDto(existing.get());
        }

        Subscriber subscriber = subscriberService.findActiveByIdOrThrow(req.subscriberId());
        Plan plan = planService.findByIdOrThrow(req.planId());
        if (!Boolean.TRUE.equals(plan.getActive())) {
            throw new BusinessValidationException("Cannot recharge with inactive plan: " + plan.getCode());
        }

        var circleResolution = circleNormalizer.resolve(req.circleCode(), subscriber, null);
        TelecomCircle circle = circleResolution.circle();

        // Determine effective tariff (check circle price override)
        BigDecimal effectiveAmount = planCircleRepository.findByCircleIdAndPlanId(circle.getId(), plan.getId())
                .map(PlanCircle::getPriceOverride)
                .orElse(plan.getPrice());

        String status = req.simulateFailure() ? "FAILED" : "SUCCESS";
        String paymentRef = "PAY-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

        Recharge recharge = Recharge.builder()
                .subscriber(subscriber)
                .plan(plan)
                .circle(circle)
                .circleInferred(circleResolution.inferred())
                .amount(effectiveAmount)
                .status(status)
                .paymentRef(paymentRef)
                .idempotencyKey(idempotencyKey)
                .build();

        Recharge saved = rechargeRepository.save(recharge);

        if ("SUCCESS".equals(status)) {
            Plan previousPlan = subscriber.getActivePlan();
            if (previousPlan == null || !Objects.equals(previousPlan.getId(), plan.getId())) {
                subscriber.setActivePlan(plan);
                planChangeRepository.save(PlanChange.builder()
                        .subscriber(subscriber)
                        .fromPlan(previousPlan)
                        .toPlan(plan)
                        .build());
            }
        }

        auditService.log("RECHARGE", saved.getId(), "INITIATE", actor,
                "Recharge " + status + " ref=" + paymentRef + " amount=" + effectiveAmount);
        return rechargeMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RechargeDto> listRecharges(
            Long subscriberId, String status, String circleCode,
            OffsetDateTime from, OffsetDateTime to, int page, int size, String sort) {

        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "createdAt", ALLOWED_SORT_FIELDS);
        Specification<Recharge> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (subscriberId != null) {
                predicates.add(cb.equal(root.get("subscriber").get("id"), subscriberId));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("status")), status.trim().toUpperCase()));
            }
            if (circleCode != null && !circleCode.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("circle").get("code")), circleCode.trim().toUpperCase()));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<RechargeDto> result = rechargeRepository.findAll(spec, pageable).map(rechargeMapper::toDto);
        return PagedResponse.from(result, sort != null ? sort : "createdAt,desc");
    }

    @Transactional(readOnly = true)
    public RechargeDto getRecharge(Long id) {
        Recharge recharge = rechargeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recharge not found: " + id));
        return rechargeMapper.toDto(recharge);
    }
}
