package com.noidafibre.telecom.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record SubscriberDto(
        Long id,
        String accountNumber,
        String fullName,
        String mobile,
        String email,
        String circleCode,
        String circleName,
        Long activePlanId,
        String activePlanName,
        String status,
        OffsetDateTime createdAt
) {
    public record CreateRequest(
            @NotBlank @Size(max = 50)
            String accountNumber,
            @NotBlank @Size(max = 100)
            String fullName,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Mobile must be a valid 10-digit Indian mobile number")
            String mobile,
            @Email @Size(max = 100)
            String email,
            @NotBlank @Size(max = 10)
            String circleCode,
            Long activePlanId
    ) {}

    public record UpdateRequest(
            @NotBlank @Size(max = 100)
            String fullName,
            @Email @Size(max = 100)
            String email,
            @Size(max = 10)
            String circleCode
    ) {}

    public record PlanChangeDto(
            Long id,
            Long fromPlanId,
            String fromPlanName,
            Long toPlanId,
            String toPlanName,
            OffsetDateTime changedAt
    ) {}
}
