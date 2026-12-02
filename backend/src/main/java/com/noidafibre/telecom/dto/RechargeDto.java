package com.noidafibre.telecom.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record RechargeDto(
        Long id,
        Long subscriberId,
        String subscriberAccount,
        Long planId,
        String planName,
        String circleCode,
        Boolean circleInferred,
        BigDecimal amount,
        String status,
        String paymentRef,
        OffsetDateTime createdAt
) {
    public record CreateRequest(
            @NotNull Long subscriberId,
            @NotNull Long planId,
            String circleCode,
            boolean simulateFailure
    ) {}

    public record UsageRecordDto(
            Long id,
            Long subscriberId,
            String towerCode,
            String rawTowerCode,
            LocalDate usageDate,
            BigDecimal dataUsedMb,
            Integer sessionCount
    ) {}

    public record UsageSummaryResponse(
            Long subscriberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal totalDataMb,
            BigDecimal averageDailyMb,
            LocalDate peakDate,
            BigDecimal peakDateMb,
            int totalSessions,
            List<UsageRecordDto> records
    ) {}
}
