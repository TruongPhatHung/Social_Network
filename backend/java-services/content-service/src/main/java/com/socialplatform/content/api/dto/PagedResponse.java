package com.socialplatform.content.api.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PagedResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        String nextCursor
) {
    public PagedResponse(
            List<T> items,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean hasNext) {
        this(items, page, size, totalElements, totalPages, hasNext, null);
    }

    public static <T> PagedResponse<T> from(Page<?> source, List<T> mappedItems) {
        return new PagedResponse<>(
                mappedItems,
                source.getNumber(),
                source.getSize(),
                source.getTotalElements(),
                source.getTotalPages(),
                source.hasNext(),
                null
        );
    }

    public static <T> PagedResponse<T> cursor(List<T> items, int size, boolean hasNext, String nextCursor) {
        return new PagedResponse<>(
                items,
                0,
                size,
                items.size(),
                hasNext ? 2 : 1,
                hasNext,
                nextCursor
        );
    }

    public static <T> PagedResponse<T> empty(int page, int size) {
        return new PagedResponse<>(List.of(), page, size, 0, 0, false, null);
    }
}
