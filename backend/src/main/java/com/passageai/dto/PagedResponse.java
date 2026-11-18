package com.passageai.dto;

import java.util.List;

/** Generic paginated wrapper returned for list endpoints. */
public record PagedResponse<T>(
        List<T> items,
        int     page,
        int     size,
        long    total,
        int     totalPages
) {
    public static <T> PagedResponse<T> of(
            List<T> items, int page, int size, long total) {
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) total / size);
        return new PagedResponse<>(items, page, size, total, totalPages);
    }
}
