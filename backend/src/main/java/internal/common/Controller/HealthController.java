package internal.common.Controller;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Liveness-style endpoint for load balancers and local smoke tests. Intentionally lightweight (no DB ping).
 * Exposed without authentication alongside {@code /api/auth/**} in security config.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    /**
     * One-time operational signal after the controller bean is ready (useful in deployment logs / support).
     */
    @PostConstruct
    void logLivenessEndpointReady() {
        log.info("Health: liveness probe ready at GET /api/health (unauthenticated, no datastore dependency)");
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health(HttpServletRequest request) {
        
        log.info("Health: liveness_check status=UP Service working");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "taskflow");
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(body);
    }

    private static String nullToDash(String value) {
        return (value == null || value.isBlank()) ? "-" : value;
    }

    private static String abbreviate(String value, int maxLen) {
        if (value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen) + "…";
    }
}
