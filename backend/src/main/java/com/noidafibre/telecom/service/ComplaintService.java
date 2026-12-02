package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.ComplaintDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.entity.Complaint;
import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.exception.ConflictException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.importer.TowerNormalizer;
import com.noidafibre.telecom.mapper.ComplaintMapper;
import com.noidafibre.telecom.repository.ComplaintRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ComplaintService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "status", "source", "category", "createdAt");

    private final ComplaintRepository complaintRepository;
    private final SubscriberService subscriberService;
    private final TowerNormalizer towerNormalizer;
    private final ComplaintDedupeService dedupeService;
    private final ComplaintMapper complaintMapper;
    private final AuditService auditService;

    @Transactional
    public ComplaintDto createComplaint(ComplaintDto.CreateRequest req, String actor) {
        Subscriber subscriber = subscriberService.findActiveByIdOrThrow(req.subscriberId());
        var towerRes = towerNormalizer.resolve(req.towerCode());
        OffsetDateTime now = OffsetDateTime.now();

        String towerIdent = towerRes.tower() != null
                ? String.valueOf(towerRes.tower().getId())
                : towerRes.rawTowerCode();

        String dedupeKey = dedupeService.computeDedupeKey(subscriber.getId(), towerIdent, req.category(), now);
        Optional<Complaint> parentOpt = dedupeService.findOpenDuplicate(dedupeKey, now);

        Complaint complaint = Complaint.builder()
                .subscriber(subscriber)
                .tower(towerRes.tower())
                .rawTowerCode(towerRes.rawTowerCode())
                .category(req.category().trim().toUpperCase())
                .description(req.description().trim())
                .source(req.source() != null ? req.source() : "WEB")
                .dedupeKey(dedupeKey)
                .status(parentOpt.isPresent() ? "DUPLICATE" : "OPEN")
                .parentComplaint(parentOpt.orElse(null))
                .build();

        Complaint saved = complaintRepository.save(complaint);
        auditService.log("COMPLAINT", saved.getId(), "CREATE", actor,
                parentOpt.isPresent()
                        ? "Auto-linked duplicate to parent complaint #" + parentOpt.get().getId()
                        : "Created complaint category=" + saved.getCategory());
        return complaintMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ComplaintDto> searchComplaints(
            Long subscriberId, String q, String status, String source,
            String circleCode, String category, OffsetDateTime from, OffsetDateTime to,
            int page, int size, String sort) {

        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "createdAt", ALLOWED_SORT_FIELDS);
        Specification<Complaint> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isNull(root.get("deletedAt")));

            if (subscriberId != null) {
                predicates.add(cb.equal(root.get("subscriber").get("id"), subscriberId));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("status")), status.trim().toUpperCase()));
            }
            if (source != null && !source.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("source")), source.trim().toUpperCase()));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("category")), category.trim().toUpperCase()));
            }
            if (circleCode != null && !circleCode.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("subscriber").get("circle").get("code")), circleCode.trim().toUpperCase()));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("category")), pattern),
                        cb.like(cb.lower(root.get("rawTowerCode")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<ComplaintDto> result = complaintRepository.findAll(spec, pageable).map(complaintMapper::toDto);
        return PagedResponse.from(result, sort != null ? sort : "createdAt,desc");
    }

    @Transactional(readOnly = true)
    public ComplaintDto getComplaintDetail(Long id) {
        Complaint complaint = findActiveByIdOrThrow(id);
        List<Complaint> linked = complaintRepository.findByParentComplaintIdAndDeletedAtIsNull(id);
        return complaintMapper.toDetailDto(complaint, linked);
    }

    @Transactional
    public ComplaintDto updateStatus(Long id, ComplaintDto.StatusUpdateRequest req, String actor) {
        Complaint complaint = findActiveByIdOrThrow(id);
        if (!Objects.equals(complaint.getVersion(), req.version())) {
            throw new ConflictException("Complaint was modified concurrently. Expected version " + complaint.getVersion());
        }
        complaint.setStatus(req.status());
        complaint.setResolutionNote(req.resolutionNote().trim());
        Complaint saved = complaintRepository.save(complaint);
        auditService.log("COMPLAINT", saved.getId(), "STATUS_UPDATE", actor,
                "Status changed to " + req.status());
        return complaintMapper.toDto(saved);
    }

    @Transactional
    public ComplaintDto mergeIntoParent(Long id, ComplaintDto.MergeRequest req, String actor) {
        if (Objects.equals(id, req.parentComplaintId())) {
            throw new BusinessValidationException("A complaint cannot be merged into itself");
        }
        Complaint child = findActiveByIdOrThrow(id);
        Complaint parent = findActiveByIdOrThrow(req.parentComplaintId());
        if ("DUPLICATE".equals(parent.getStatus()) && parent.getParentComplaint() != null) {
            throw new BusinessValidationException("Target parent complaint is itself a duplicate");
        }

        child.setParentComplaint(parent);
        child.setStatus("DUPLICATE");
        if (req.note() != null && !req.note().isBlank()) {
            child.setResolutionNote(req.note().trim());
        }
        Complaint saved = complaintRepository.save(child);
        auditService.log("COMPLAINT", saved.getId(), "MERGE", actor,
                "Merged complaint #" + id + " into parent #" + parent.getId());
        return complaintMapper.toDto(saved);
    }

    @Transactional
    public void softDeleteComplaint(Long id, String actor) {
        Complaint complaint = findActiveByIdOrThrow(id);
        complaint.setDeletedAt(OffsetDateTime.now());
        complaintRepository.save(complaint);
        auditService.log("COMPLAINT", id, "SOFT_DELETE", actor, "Soft-deleted complaint #" + id);
    }

    public Complaint findActiveByIdOrThrow(Long id) {
        return complaintRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found: " + id));
    }
}
