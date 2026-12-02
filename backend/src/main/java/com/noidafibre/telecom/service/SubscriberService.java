package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.dto.SubscriberDto;
import com.noidafibre.telecom.entity.Plan;
import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.exception.DuplicateResourceException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.mapper.SubscriberMapper;
import com.noidafibre.telecom.repository.PlanChangeRepository;
import com.noidafibre.telecom.repository.PlanRepository;
import com.noidafibre.telecom.repository.SubscriberRepository;
import com.noidafibre.telecom.repository.TelecomCircleRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SubscriberService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "fullName", "accountNumber", "createdAt", "status");

    private final SubscriberRepository subscriberRepository;
    private final TelecomCircleRepository circleRepository;
    private final PlanRepository planRepository;
    private final PlanChangeRepository planChangeRepository;
    private final SubscriberMapper subscriberMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public PagedResponse<SubscriberDto> searchSubscribers(String q, String circleCode, String status, int page, int size, String sort) {
        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "id", ALLOWED_SORT_FIELDS);
        Specification<Subscriber> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isNull(root.get("deletedAt")));

            if (circleCode != null && !circleCode.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("circle").get("code")), circleCode.trim().toUpperCase()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("status")), status.trim().toUpperCase()));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("mobile")), pattern),
                        cb.like(cb.lower(root.get("accountNumber")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<SubscriberDto> result = subscriberRepository.findAll(spec, pageable).map(subscriberMapper::toDto);
        return PagedResponse.from(result, sort != null ? sort : "id,asc");
    }

    @Transactional(readOnly = true)
    public SubscriberDto getSubscriber(Long id) {
        return subscriberMapper.toDto(findActiveByIdOrThrow(id));
    }

    @Transactional
    public SubscriberDto createSubscriber(SubscriberDto.CreateRequest req, String actor) {
        if (subscriberRepository.existsByAccountNumber(req.accountNumber())) {
            throw new DuplicateResourceException("Account number already exists: " + req.accountNumber());
        }
        if (subscriberRepository.existsByMobile(req.mobile())) {
            throw new DuplicateResourceException("Mobile number already registered: " + req.mobile());
        }
        TelecomCircle circle = circleRepository.findByCodeIgnoreCase(req.circleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + req.circleCode()));
        Plan plan = req.activePlanId() != null
                ? planRepository.findById(req.activePlanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + req.activePlanId()))
                : null;

        Subscriber sub = Subscriber.builder()
                .accountNumber(req.accountNumber().trim().toUpperCase())
                .fullName(req.fullName().trim())
                .mobile(req.mobile().trim())
                .email(req.email())
                .circle(circle)
                .activePlan(plan)
                .status("ACTIVE")
                .build();
        Subscriber saved = subscriberRepository.save(sub);
        auditService.log("SUBSCRIBER", saved.getId(), "CREATE", actor, "Created subscriber " + saved.getAccountNumber());
        return subscriberMapper.toDto(saved);
    }

    @Transactional
    public SubscriberDto updateSubscriber(Long id, SubscriberDto.UpdateRequest req, String actor) {
        Subscriber sub = findActiveByIdOrThrow(id);
        sub.setFullName(req.fullName().trim());
        sub.setEmail(req.email());
        if (req.circleCode() != null && !req.circleCode().isBlank()) {
            TelecomCircle circle = circleRepository.findByCodeIgnoreCase(req.circleCode())
                    .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + req.circleCode()));
            sub.setCircle(circle);
        }
        Subscriber saved = subscriberRepository.save(sub);
        auditService.log("SUBSCRIBER", saved.getId(), "UPDATE", actor, "Updated subscriber " + saved.getAccountNumber());
        return subscriberMapper.toDto(saved);
    }

    @Transactional
    public void softDeleteSubscriber(Long id, String actor) {
        Subscriber sub = findActiveByIdOrThrow(id);
        sub.setDeletedAt(OffsetDateTime.now());
        sub.setStatus("DELETED");
        subscriberRepository.save(sub);
        auditService.log("SUBSCRIBER", id, "SOFT_DELETE", actor, "Soft-deleted subscriber " + sub.getAccountNumber());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SubscriberDto.PlanChangeDto> getPlanHistory(Long subscriberId, int page, int size) {
        findActiveByIdOrThrow(subscriberId);
        Pageable pageable = PaginationHelper.toPageable(page, size, "changedAt,desc", "changedAt", Set.of("changedAt"));
        Page<SubscriberDto.PlanChangeDto> result = planChangeRepository
                .findBySubscriberIdOrderByChangedAtDesc(subscriberId, pageable)
                .map(subscriberMapper::toPlanChangeDto);
        return PagedResponse.from(result, "changedAt,desc");
    }

    public Subscriber findActiveByIdOrThrow(Long id) {
        return subscriberRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscriber not found: " + id));
    }
}
