package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.AdminDto;
import com.noidafibre.telecom.dto.PagedResponse;
import com.noidafibre.telecom.dto.PaginationHelper;
import com.noidafibre.telecom.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminStatsController {

    private final SubscriberRepository subscriberRepository;
    private final PlanRepository planRepository;
    private final RechargeRepository rechargeRepository;
    private final ComplaintRepository complaintRepository;
    private final AuditLogRepository auditLogRepository;

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public AdminDto.DashboardStats getStats() {
        long subs = subscriberRepository.count();
        long plans = planRepository.count();
        long recharges = rechargeRepository.count();
        long openComplaints = complaintRepository.countByStatusInAndDeletedAtIsNull(List.of("OPEN", "IN_PROGRESS"));
        long duplicateComplaints = complaintRepository.countByStatusInAndDeletedAtIsNull(List.of("DUPLICATE"));

        return new AdminDto.DashboardStats(subs, plans, recharges, openComplaints, duplicateComplaints, List.of());
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public PagedResponse<AdminDto.AuditLogDto> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        Pageable pageable = PaginationHelper.toPageable(page, size, sort, "createdAt", Set.of("id", "createdAt", "entityType", "action"));
        Page<AdminDto.AuditLogDto> result = auditLogRepository.findAll(pageable)
                .map(a -> new AdminDto.AuditLogDto(
                        a.getId(), a.getEntityType(), a.getEntityId(), a.getAction(), a.getActor(), a.getDetail(), a.getCreatedAt()));
        return PagedResponse.from(result, sort);
    }
}
