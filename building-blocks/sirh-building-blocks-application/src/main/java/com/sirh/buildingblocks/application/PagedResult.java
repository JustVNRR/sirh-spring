package com.sirh.buildingblocks.application;

import java.util.List;

public record PagedResult<T>(
        List<T> items,
        int page,
        int pageSize,
        long totalCount,
        int totalPages) {

    public PagedResult {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public static <T> PagedResult<T> of(List<T> items, int page, int pageSize, long totalCount) {
        int totalPages = pageSize <= 0 ? 0 : (int) Math.ceil((double) totalCount / (double) pageSize);
        return new PagedResult<>(items, page, pageSize, totalCount, totalPages);
    }
}
