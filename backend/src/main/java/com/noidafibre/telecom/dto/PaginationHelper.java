package com.noidafibre.telecom.dto;

import com.noidafibre.telecom.exception.BusinessValidationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PaginationHelper {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private PaginationHelper() {}

    public static Pageable toPageable(int page, int size, String sortParam, String defaultField, Set<String> allowedFields) {
        if (page < 0) {
            throw new BusinessValidationException("Page index must be >= 0");
        }
        int clampedSize = Math.min(Math.max(size <= 0 ? DEFAULT_SIZE : size, 1), MAX_SIZE);

        String field = defaultField;
        Sort.Direction direction = Sort.Direction.ASC;

        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",", 2);
            String candidate = parts[0].trim();
            if (!allowedFields.contains(candidate)) {
                throw new BusinessValidationException("Invalid sort field: " + candidate + ". Allowed: " + allowedFields);
            }
            field = candidate;
            if (parts.length == 2 && "desc".equalsIgnoreCase(parts[1].trim())) {
                direction = Sort.Direction.DESC;
            }
        }
        return PageRequest.of(page, clampedSize, Sort.by(direction, field));
    }
}
