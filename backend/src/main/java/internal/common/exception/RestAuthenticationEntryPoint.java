package internal.common.exception;

import internal.common.auth.JwtAuthFailureKind;
import internal.common.auth.JwtAuthRequestAttributes;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Invoked when a request hits a secured endpoint without valid authentication (no or bad JWT).
 * Returns JSON 401 instead of redirecting to a login page.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        String path = request.getRequestURI();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Object classified = request.getAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND);
        if (classified instanceof JwtAuthFailureKind kind) {
            log.debug("security: unauthenticated request path={} jwtFailure={}", path, kind.name());
            objectMapper.writeValue(response.getOutputStream(),
                    ErrorResponse.of(kind.getErrorCode(), kind.getMessage()));
            return;
        }

        String msg = "Authentication is required. Send a valid access token: Authorization: Bearer <access_token>.";
        if (authException != null && authException.getMessage() != null) {
            String springMsg = authException.getMessage();
            if (!springMsg.contains("Full authentication is required to access this resource")) {
                msg = springMsg;
            }
        }
        log.warn("security: unauthenticated request (no classified JWT failure) path={} authExceptionType={}",
                path, authException != null ? authException.getClass().getSimpleName() : "none");
        objectMapper.writeValue(response.getOutputStream(),
                ErrorResponse.of(ErrorCode.AUTH_NOT_AUTHENTICATED, msg));
    }
}
