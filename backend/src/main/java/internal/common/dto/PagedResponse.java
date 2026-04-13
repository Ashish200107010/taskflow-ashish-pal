package internal.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Standard paginated list envelope: current slice, page index, page size, and totals for clients to build UI.
 *
 * @param <T> element type in this page
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PagedResponse<T>(
        List<T> items,
        int page,
        int limit,
        long totalElements,
        int totalPages
) {
    public static <T> PagedResponse<T> of(List<T> items, int page, int limit, long totalElements) {
        int tp = limit > 0 ? (int) Math.ceil((double) totalElements / (double) limit) : 0;
        return new PagedResponse<>(items, page, limit, totalElements, tp);
    }
}
