package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.CircleDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.entity.Tower;
import com.noidafibre.telecom.exception.DuplicateResourceException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.mapper.CircleMapper;
import com.noidafibre.telecom.repository.ComplaintRepository;
import com.noidafibre.telecom.repository.TelecomCircleRepository;
import com.noidafibre.telecom.repository.TowerRepository;
import com.noidafibre.telecom.repository.UsageRecordRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CircleAndTowerService {

    private static final Set<String> ALLOWED_TOWER_SORTS = Set.of("id", "towerCode", "status", "createdAt");

    private final TelecomCircleRepository circleRepository;
    private final TowerRepository towerRepository;
    private final UsageRecordRepository usageRecordRepository;
    private final ComplaintRepository complaintRepository;
    private final CircleMapper circleMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<CircleDto> listCircles() {
        return circleRepository.findAll().stream()
                .map(circleMapper::toDto)
                .toList();
    }

    @Transactional
    public CircleDto createCircle(CircleDto.Request req, String actor) {
        if (circleRepository.existsByCodeIgnoreCase(req.code())) {
            throw new DuplicateResourceException("Circle code already exists: " + req.code());
        }
        TelecomCircle circle = TelecomCircle.builder()
                .code(req.code().toUpperCase())
                .name(req.name().trim())
                .state(req.state().trim())
                .build();
        TelecomCircle saved = circleRepository.save(circle);
        auditService.log("CIRCLE", saved.getId(), "CREATE", actor, "Created circle " + saved.getCode());
        return circleMapper.toDto(saved);
    }

    @Transactional
    public CircleDto updateCircle(Long id, CircleDto.Request req, String actor) {
        TelecomCircle circle = circleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + id));
        circle.setCode(req.code().toUpperCase());
        circle.setName(req.name().trim());
        circle.setState(req.state().trim());
        TelecomCircle saved = circleRepository.save(circle);
        auditService.log("CIRCLE", saved.getId(), "UPDATE", actor, "Updated circle " + saved.getCode());
        return circleMapper.toDto(saved);
    }

    @Transactional
    public void deleteCircle(Long id, String actor) {
        TelecomCircle circle = circleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + id));
        circleRepository.delete(circle);
        auditService.log("CIRCLE", id, "DELETE", actor, "Deleted circle " + circle.getCode());
    }

    @Transactional(readOnly = true)
    public PagedResponse<CircleDto.TowerDto> listTowers(String circleCode, String status, String q, int page, int size, String sort) {
        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "towerCode", ALLOWED_TOWER_SORTS);
        Specification<Tower> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (circleCode != null && !circleCode.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("circle").get("code")), circleCode.trim().toUpperCase()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("status")), status.trim().toUpperCase()));
            }
            if (q != null && !q.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("towerCode")), "%" + q.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<CircleDto.TowerDto> result = towerRepository.findAll(spec, pageable).map(circleMapper::toTowerDto);
        return PagedResponse.from(result, sort != null ? sort : "towerCode,asc");
    }

    @Transactional
    public CircleDto.TowerDto createTower(CircleDto.TowerRequest req, String actor) {
        if (towerRepository.existsByTowerCodeIgnoreCase(req.towerCode())) {
            throw new DuplicateResourceException("Tower code already exists: " + req.towerCode());
        }
        TelecomCircle circle = circleRepository.findByCodeIgnoreCase(req.circleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + req.circleCode()));
        Tower tower = Tower.builder()
                .towerCode(req.towerCode().trim().toUpperCase())
                .circle(circle)
                .lat(req.lat())
                .lng(req.lng())
                .status(req.status() != null ? req.status() : "ACTIVE")
                .build();
        Tower saved = towerRepository.save(tower);
        auditService.log("TOWER", saved.getId(), "CREATE", actor, "Created tower " + saved.getTowerCode());
        return circleMapper.toTowerDto(saved);
    }

    @Transactional
    public CircleDto.TowerDto updateTower(Long id, CircleDto.TowerRequest req, String actor) {
        Tower tower = towerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tower not found: " + id));
        TelecomCircle circle = circleRepository.findByCodeIgnoreCase(req.circleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + req.circleCode()));
        tower.setTowerCode(req.towerCode().trim().toUpperCase());
        tower.setCircle(circle);
        tower.setLat(req.lat());
        tower.setLng(req.lng());
        if (req.status() != null) {
            tower.setStatus(req.status());
        }
        Tower saved = towerRepository.save(tower);
        auditService.log("TOWER", saved.getId(), "UPDATE", actor, "Updated tower " + saved.getTowerCode());
        return circleMapper.toTowerDto(saved);
    }

    @Transactional(readOnly = true)
    public List<CircleDto.UnmatchedTowerSummary> getUnmatchedTowers() {
        Map<String, long[]> counts = new LinkedHashMap<>();
        for (Object[] row : usageRecordRepository.countUnmatchedTowers()) {
            String code = (String) row[0];
            long count = ((Number) row[1]).longValue();
            counts.computeIfAbsent(code, k -> new long[2])[0] = count;
        }
        for (Object[] row : complaintRepository.countUnmatchedTowers()) {
            String code = (String) row[0];
            long count = ((Number) row[1]).longValue();
            counts.computeIfAbsent(code, k -> new long[2])[1] = count;
        }
        return counts.entrySet().stream()
                .map(e -> new CircleDto.UnmatchedTowerSummary(
                        e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[0] + e.getValue()[1]))
                .toList();
    }

    @Transactional
    public Map<String, Object> mapUnmatchedTower(String rawCode, Long targetTowerId, String actor) {
        Tower tower = towerRepository.findById(targetTowerId)
                .orElseThrow(() -> new ResourceNotFoundException("Target tower not found: " + targetTowerId));
        int updatedUsage = usageRecordRepository.backfillTower(rawCode, tower.getId());
        int updatedComplaints = complaintRepository.backfillTower(rawCode, tower.getId());
        auditService.log("TOWER_MAPPING", tower.getId(), "BACKFILL", actor,
                "Mapped raw code '" + rawCode + "' -> " + tower.getTowerCode() +
                        " (usage=" + updatedUsage + ", complaints=" + updatedComplaints + ")");
        return Map.of(
                "rawCode", rawCode,
                "mappedTowerCode", tower.getTowerCode(),
                "usageRecordsUpdated", updatedUsage,
                "complaintsUpdated", updatedComplaints
        );
    }
}
