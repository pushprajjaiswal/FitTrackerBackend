package com.pushprajjaiswal.fittracker.common.response;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Stable, client-facing shape for paginated results. Deliberately does not
 * serialize Spring Data's {@link Page} directly - that type's JSON shape is
 * an implementation detail of the pagination library, not an API contract.
 */
public record PageResponse<T>(
        List<T> items, int page, int size, long totalElements, int totalPages, boolean hasNext) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext());
    }
}
