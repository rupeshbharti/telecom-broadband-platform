package com.noidafibre.telecom.exception;

import java.time.OffsetDateTime;
import java.util.List;

public record ApiErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        String requestId,
        List<FieldErrorDetail> details
) {
    public record FieldErrorDetail(String field, String message) {}
}
