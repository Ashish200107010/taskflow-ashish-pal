package internal.common.web;

/**
 * Normalizes {@code page} and {@code limit} query parameters for list APIs.
 */
public final class PaginationDefaults {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 100;

    private PaginationDefaults() {
    }

    public static int normalizePage(Integer page) {
        if (page == null || page < 0) {
            return DEFAULT_PAGE;
        }
        return page;
    }

    public static int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }
}
