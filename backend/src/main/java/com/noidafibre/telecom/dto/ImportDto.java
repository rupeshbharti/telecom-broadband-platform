package com.noidafibre.telecom.dto;

import java.time.OffsetDateTime;

public record ImportDto() {
    public record Summary(
            String batchId,
            int totalRows,
            int acceptedCount,
            int rejectedCount,
            int duplicateSkippedCount,
            int inferredCircleCount,
            int unmatchedTowerCount
    ) {}

    public record RejectionDto(
            Long id,
            String batchId,
            Integer rowNumber,
            String rawContent,
            String reason,
            OffsetDateTime createdAt
    ) {}
}
