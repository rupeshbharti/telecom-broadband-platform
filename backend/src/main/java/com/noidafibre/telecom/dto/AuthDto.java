package com.noidafibre.telecom.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record AuthDto() {

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "^[a-zA-Z0-9_.-]+$")
            String username,
            @NotBlank @Size(min = 8, max = 100)
            String password,
            @NotBlank @Size(max = 100)
            String fullName,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Mobile must be a valid 10-digit Indian mobile number")
            String mobile,
            @Email @Size(max = 100)
            String email,
            @NotBlank @Size(max = 10)
            String circleCode,
            String accountNumber
    ) {}

    public record RefreshRequest(
            String refreshToken
    ) {}

    public record TokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            UserProfile user
    ) {}

    public record UserProfile(
            Long id,
            String username,
            String role,
            Long subscriberId,
            Boolean enabled,
            OffsetDateTime createdAt
    ) {}

    public record AdminUserCreateRequest(
            @NotBlank @Size(min = 3, max = 50)
            String username,
            @NotBlank @Size(min = 8, max = 100)
            String password,
            @NotBlank @Pattern(regexp = "^(USER|STAFF|ADMIN)$")
            String role,
            Long subscriberId
    ) {}

    public record AdminUserUpdateRequest(
            @NotBlank @Pattern(regexp = "^(USER|STAFF|ADMIN)$")
            String role,
            boolean enabled
    ) {}
}
