package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.dto.PlanDto;
import com.noidafibre.telecom.entity.Plan;
import com.noidafibre.telecom.entity.PlanCircle;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.exception.ConflictException;
import com.noidafibre.telecom.exception.DuplicateResourceException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.mapper.PlanMapper;
import com.noidafibre.telecom.repository.PlanCircleRepository;
import com.noidafibre.telecom.repository.PlanRepository;
import com.noidafibre.telecom.repository.RechargeRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlanService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "price", "validityDays", "dataQuotaGb", "speedMbps", "name"
    );

    private final PlanRepository planRepository;
    private final PlanCircleRepository planCircleRepository;
    private final RechargeRepository rechargeRepository;
    private final PlanMapper planMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public PagedResponse<PlanDto> listPlans(
            String circleCode,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer validity,
            BigDecimal minDataGb,
            String q,
            Boolean activeOnly,
            int page,
            int size,
            String sort) {

        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "price", ALLOWED_SORT_FIELDS);
        Specification<Plan> spec = buildSpec(circleCode, minPrice, maxPrice, validity, minDataGb, q, activeOnly);

        Page<Plan> result = planRepository.findAll(spec, pageable);
        Map<Long, BigDecimal> overrideMap = resolveOverrides(circleCode, result.getContent());

        Page<PlanDto> dtoPage = result.map(p -> planMapper.toDtoWithEffectivePrice(p, overrideMap.get(p.getId())));
        return PagedResponse.from(dtoPage, sort != null ? sort : "price,asc");
    }

    @Transactional(readOnly = true)
    public PlanDto getPlan(Long id, String circleCode) {
        Plan plan = findByIdOrThrow(id);
        Map<Long, BigDecimal> overrideMap = resolveOverrides(circleCode, List.of(plan));
        return planMapper.toDtoWithEffectivePrice(plan, overrideMap.get(plan.getId()));
    }

    @Transactional(readOnly = true)
    public PlanDto.ComparisonResponse comparePlans(List<Long> ids, String circleCode) {
        if (ids == null || ids.size() < 2 || ids.size() > 3) {
            throw new BusinessValidationException("Comparison requires between 2 and 3 plan IDs");
        }
        List<Plan> plans = planRepository.findByIdIn(ids);
        if (plans.size() != ids.size()) {
            throw new ResourceNotFoundException("One or more requested plans were not found");
        }

        Map<Long, BigDecimal> overrideMap = resolveOverrides(circleCode, plans);
        Map<Long, Plan> byId = plans.stream().collect(Collectors.toMap(Plan::getId, p -> p));

        List<PlanDto.ComparisonItem> items = ids.stream()
                .map(byId::get)
                .map(p -> {
                    BigDecimal effectivePrice = overrideMap.getOrDefault(p.getId(), p.getPrice());
                    BigDecimal costPerGb = effectivePrice.divide(p.getDataQuotaGb(), 4, RoundingMode.HALF_UP);
                    BigDecimal costPerDay = effectivePrice.divide(BigDecimal.valueOf(p.getValidityDays()), 2, RoundingMode.HALF_UP);
                    return new PlanDto.ComparisonItem(
                            p.getId(),
                            p.getCode(),
                            p.getName(),
                            effectivePrice,
                            p.getValidityDays(),
                            p.getDataQuotaGb(),
                            p.getSpeedMbps(),
                            p.getFupSpeedMbps(),
                            p.getOttBenefits(),
                            costPerGb,
                            costPerDay
                    );
                })
                .toList();

        return new PlanDto.ComparisonResponse(circleCode != null ? circleCode.toUpperCase() : "ALL", items);
    }

    @Transactional
    public PlanDto createPlan(PlanDto.CreateRequest req, String actor) {
        if (planRepository.existsByCodeIgnoreCase(req.code())) {
            throw new DuplicateResourceException("Plan with code '" + req.code() + "' already exists");
        }
        Plan plan = Plan.builder()
                .code(req.code().toUpperCase())
                .name(req.name().trim())
                .price(req.price())
                .validityDays(req.validityDays())
                .dataQuotaGb(req.dataQuotaGb())
                .speedMbps(req.speedMbps())
                .fupSpeedMbps(req.fupSpeedMbps())
                .ottBenefits(req.ottBenefits())
                .active(req.active() != null ? req.active() : true)
                .build();

        Plan saved = planRepository.save(plan);
        auditService.log("PLAN", saved.getId(), "CREATE", actor, "Created plan " + saved.getCode());
        return planMapper.toDto(saved);
    }

    @Transactional
    public PlanDto updatePlan(Long id, PlanDto.UpdateRequest req, String actor) {
        Plan plan = findByIdOrThrow(id);
        if (!Objects.equals(plan.getVersion(), req.version())) {
            throw new ConflictException("Plan was modified concurrently. Expected version " + plan.getVersion());
        }
        plan.setName(req.name().trim());
        plan.setPrice(req.price());
        plan.setValidityDays(req.validityDays());
        plan.setDataQuotaGb(req.dataQuotaGb());
        plan.setSpeedMbps(req.speedMbps());
        plan.setFupSpeedMbps(req.fupSpeedMbps());
        plan.setOttBenefits(req.ottBenefits());
        plan.setActive(req.active());

        Plan saved = planRepository.save(plan);
        auditService.log("PLAN", saved.getId(), "UPDATE", actor, "Updated plan " + saved.getCode());
        return planMapper.toDto(saved);
    }

    @Transactional
    public void deleteOrDeactivatePlan(Long id, String actor) {
        Plan plan = findByIdOrThrow(id);
        if (rechargeRepository.existsByPlanId(id)) {
            plan.setActive(false);
            planRepository.save(plan);
            auditService.log("PLAN", id, "DEACTIVATE", actor, "Deactivated plan with recharge history: " + plan.getCode());
        } else {
            planRepository.delete(plan);
            auditService.log("PLAN", id, "DELETE", actor, "Hard-deleted plan: " + plan.getCode());
        }
    }

    public Plan findByIdOrThrow(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + id));
    }

    private Map<Long, BigDecimal> resolveOverrides(String circleCode, List<Plan> plans) {
        if (circleCode == null || circleCode.isBlank() || plans.isEmpty()) {
            return Map.of();
        }
        List<Long> planIds = plans.stream().map(Plan::getId).toList();
        return planCircleRepository.findByCircleCodeAndPlanIdIn(circleCode, planIds).stream()
                .filter(pc -> pc.getPriceOverride() != null)
                .collect(Collectors.toMap(pc -> pc.getPlan().getId(), PlanCircle::getPriceOverride));
    }

    private Specification<Plan> buildSpec(
            String circleCode, BigDecimal minPrice, BigDecimal maxPrice,
            Integer validity, BigDecimal minDataGb, String q, Boolean activeOnly) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (Boolean.TRUE.equals(activeOnly)) {
                predicates.add(cb.isTrue(root.get("active")));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (validity != null) {
                predicates.add(cb.equal(root.get("validityDays"), validity));
            }
            if (minDataGb != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dataQuotaGb"), minDataGb));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("code")), pattern),
                        cb.like(cb.lower(root.get("ottBenefits")), pattern)
                ));
            }
            if (circleCode != null && !circleCode.isBlank() && !"ALL".equalsIgnoreCase(circleCode)) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<PlanCircle> pcRoot = sub.from(PlanCircle.class);
                sub.select(pcRoot.get("plan").get("id"))
                        .where(cb.equal(cb.upper(pcRoot.get("circle").get("code")), circleCode.trim().toUpperCase()));
                predicates.add(root.get("id").in(sub));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
