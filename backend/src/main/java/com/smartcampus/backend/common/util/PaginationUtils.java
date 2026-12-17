package com.smartcampus.backend.common.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

/**
 * Normalizes pagination size and validates sort fields against an allow-list.
 */
public final class PaginationUtils {

    private static final int MAX_PAGE_SIZE = 100;

    private PaginationUtils() {
    }

    public static Pageable toPageable(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String defaultSortBy,
            Set<String> allowedSortFields
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String resolvedSort = (sortBy != null && allowedSortFields.contains(sortBy))
                ? sortBy
                : defaultSortBy;
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return PageRequest.of(safePage, safeSize, Sort.by(direction, resolvedSort));
    }
}
