package com.aurelia.hotel.utility;

import com.aurelia.hotel.dto.PagedResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginationSupportTest {

    @Test
    void paginatesAndFiltersSearchResults() {
        List<String> source = List.of("A101", "A102", "B201", "B202");

        Object result = PaginationSupport.paginate(
                source,
                1,
                2,
                "A",
                value -> PaginationSupport.matches("A", value),
                value -> true
        );

        assertTrue(result instanceof PagedResponse<?>);
        PagedResponse<?> page = (PagedResponse<?>) result;
        assertEquals(2, page.totalItems());
        assertEquals(1, page.totalPages());
        assertEquals(List.of(), page.items());
    }

    @Test
    void preservesUnpagedCompatibility() {
        List<String> source = List.of("A101", "A102", "B201");

        Object result = PaginationSupport.paginate(
                source,
                -1,
                20,
                "A",
                value -> PaginationSupport.matches("A", value),
                value -> true
        );

        assertEquals(List.of("A101", "A102"), result);
    }
}
