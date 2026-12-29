package com.aurelia.hotel.utility;

import com.aurelia.hotel.dto.PagedResponse;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public final class PaginationSupport {
    public static final int MAX_PAGE_SIZE = 100;

    private PaginationSupport() {
    }

    public static <T> Object paginate(
            List<T> source,
            int page,
            int size,
            String search,
            Predicate<T> searchPredicate,
            Predicate<T> statusPredicate
    ) {
        if (page < -1) {
            throw new IllegalArgumentException("page must be -1 or greater");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("size must be greater than zero");
        }
        if (size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must not exceed " + MAX_PAGE_SIZE);
        }

        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<T> filtered = source.stream()
                .filter(item -> normalizedSearch.isEmpty() || searchPredicate.test(item))
                .filter(statusPredicate)
                .toList();

        if (page == -1) {
            return filtered;
        }

        int totalPages = (int) Math.ceil((double) filtered.size() / size);
        int fromIndex = page * size;
        if (fromIndex >= filtered.size()) {
            return new PagedResponse<>(
                    List.of(),
                    page,
                    size,
                    filtered.size(),
                    totalPages
            );
        }

        int toIndex = Math.min(fromIndex + size, filtered.size());
        return new PagedResponse<>(
                filtered.subList(fromIndex, toIndex),
                page,
                size,
                filtered.size(),
                totalPages
        );
    }

    public static boolean matches(String search, String... fields) {
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        if (normalizedSearch.isEmpty()) {
            return true;
        }
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(normalizedSearch)) {
                return true;
            }
        }
        return false;
    }

    public static boolean matchesStatus(String status, String value) {
        return status == null || status.isBlank()
                || (value != null && value.equalsIgnoreCase(status.trim()));
    }
}
