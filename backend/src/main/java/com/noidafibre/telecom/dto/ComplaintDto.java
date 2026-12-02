package com.noidafibre.telecom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public record ComplaintDto(
        Long id,
        Long subscriberId,
        String subscriberName,
        String towerCode,
        String rawTowerCode,
        String category,
        String description,
        String status,
        String source,
        String dedupeKey,
        Long parentComplaintId,
        Long duplicateOf,
        String resolutionNote,
        Long version,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<ComplaintDto> linkedDuplicates
) {
    public record CreateRequest(
            @NotNull Long subscriberId,
            String towerCode,
            @NotBlank @Size(max = 50)
            String category,
            @NotBlank @Size(min = 10, max = 1000)
            String description,
            @Pattern(regexp = "^(APP|CALL_CENTRE|WEB)$", message = "Source must be APP, CALL_CENTRE, or WEB")
            String source
    ) {}

    public record StatusUpdateRequest(
            @NotBlank @Pattern(regexp = "^(OPEN|IN_PROGRESS|RESOLVED|CLOSED)$")
            String status,
            @NotBlank @Size(min = 5, max = 1000)
            String resolutionNote,
            @NotNull
            Long version
    ) {}

    public record MergeRequest(
            @NotNull Long parentComplaintId,
            String note
    ) {}
}
