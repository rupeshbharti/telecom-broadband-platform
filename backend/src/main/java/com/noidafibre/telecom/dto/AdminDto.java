package com.noidafibre.telecom.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record AdminDto() {
    public record DashboardStats(
            long totalSubscribers,
            long activePlans,
            long totalRecharges,
            long openComplaints,
            long duplicateComplaints,
            List<TopPlanStat> topPlans
    ) {}

    public record TopPlanStat(
            String planCode,
            String planName,
            long rechargeCount
    ) {}

    public record AuditLogDto(
            Long id,
            String entityType,
            Long entityId,
            String action,
            String actor,
            String detail,
            OffsetDateTime createdAt
    ) {}
}
