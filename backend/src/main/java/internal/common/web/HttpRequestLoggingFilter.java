package internal.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Writes one log line per HTTP request after the response is produced (success or error).
 * <p>
 * Spring Boot does not log successful MVC dispatches at INFO by default, so APIs can appear
 * &quot;silent&quot; in {@code logs/taskflow.log} unless you add this or enable DEBUG on
 * {@code org.springframework.web}. This filter records method, path, status, and duration.
 * <p>
 * Registered via {@link HttpRequestLoggingConfig} at highest precedence so duration covers the full chain.
 */
public class HttpRequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(HttpRequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startNanos = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            String uri = request.getRequestURI();
            String method = request.getMethod();
            int status = response.getStatus();
            if (isHealthCheck(uri)) {
                log.debug("http_request method={} path={} status={} durationMs={}", method, uri, status, durationMs);
            } else if (status >= 500) {
                log.error("http_request method={} path={} status={} durationMs={}", method, uri, status, durationMs);
            } else if (status >= 400) {
                log.warn("http_request method={} path={} status={} durationMs={}", method, uri, status, durationMs);
            } else {
                log.info("http_request method={} path={} status={} durationMs={}", method, uri, status, durationMs);
            }
        }
    }

    private static boolean isHealthCheck(String uri) {
        return uri != null && uri.endsWith("/api/health");
    }
}
