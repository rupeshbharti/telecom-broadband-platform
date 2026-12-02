package com.noidafibre.telecom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CircleDto(
        Long id,
        String code,
        String name,
        String state,
        OffsetDateTime createdAt
) {
    public record Request(
            @NotBlank @Size(max = 10) @Pattern(regexp = "^[A-Z0-9]+$", message = "Circle code must be uppercase alphanumeric")
            String code,
            @NotBlank @Size(max = 100)
            String name,
            @NotBlank @Size(max = 100)
            String state
    ) {}

    public record TowerDto(
            Long id,
            String towerCode,
            String circleCode,
            BigDecimal lat,
            BigDecimal lng,
            String status,
            OffsetDateTime createdAt
    ) {}

    public record TowerRequest(
            @NotBlank @Size(max = 50)
            String towerCode,
            @NotBlank @Size(max = 10)
            String circleCode,
            BigDecimal lat,
            BigDecimal lng,
            @Pattern(regexp = "^(ACTIVE|MAINTENANCE|DECOMMISSIONED)$")
            String status
    ) {}

    public record UnmatchedTowerSummary(
            String rawTowerCode,
            long usageRecordCount,
            long complaintCount,
            long totalCount
    ) {}
}
