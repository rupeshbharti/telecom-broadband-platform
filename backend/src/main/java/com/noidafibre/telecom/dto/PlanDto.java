package com.noidafibre.telecom.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PlanDto(
        Long id,
        String code,
        String name,
        BigDecimal price,
        BigDecimal effectivePrice,
        Integer validityDays,
        BigDecimal dataQuotaGb,
        Integer speedMbps,
        Integer fupSpeedMbps,
        String ottBenefits,
        Boolean active,
        Long version,
        OffsetDateTime createdAt
) {
    public record CreateRequest(
            @NotBlank @Size(max = 50) @Pattern(regexp = "^[A-Z0-9_-]+$", message = "Code must be uppercase alphanumeric with hyphens/underscores")
            String code,
            @NotBlank @Size(max = 100)
            String name,
            @NotNull @DecimalMin("1.00")
            BigDecimal price,
            @NotNull @Min(1) @Max(365)
            Integer validityDays,
            @NotNull @DecimalMin("1.0")
            BigDecimal dataQuotaGb,
            @NotNull @Min(1)
            Integer speedMbps,
            @NotNull @Min(1)
            Integer fupSpeedMbps,
            String ottBenefits,
            Boolean active
    ) {}

    public record UpdateRequest(
            @NotBlank @Size(max = 100)
            String name,
            @NotNull @DecimalMin("1.00")
            BigDecimal price,
            @NotNull @Min(1) @Max(365)
            Integer validityDays,
            @NotNull @DecimalMin("1.0")
            BigDecimal dataQuotaGb,
            @NotNull @Min(1)
            Integer speedMbps,
            @NotNull @Min(1)
            Integer fupSpeedMbps,
            String ottBenefits,
            @NotNull
            Boolean active,
            @NotNull
            Long version
    ) {}

    public record ComparisonItem(
            Long id,
            String code,
            String name,
            BigDecimal effectivePrice,
            Integer validityDays,
            BigDecimal dataQuotaGb,
            Integer speedMbps,
            Integer fupSpeedMbps,
            String ottBenefits,
            BigDecimal costPerGb,
            BigDecimal costPerDay
    ) {}

    public record ComparisonResponse(
            String circleCode,
            java.util.List<ComparisonItem> plans
    ) {}
}
