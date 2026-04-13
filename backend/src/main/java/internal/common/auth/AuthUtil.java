package internal.common.auth;

import internal.auth.Service.UserPrincipal;
import internal.common.exception.ErrorCode;
import internal.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Helpers for controller/service code that needs the authenticated user's id from the current request.
 * <p>
 * Relies on {@link SecurityContextHolder} populated by {@link internal.auth.Utils.JwtAuthenticationFilter};
 * must only be called on authenticated threads (after JWT validation).
 */
public final class AuthUtil {

    private AuthUtil() {}

    /**
     * @return the authenticated user's id (from {@code UserPrincipal}, populated by the JWT filter)
     * @throws UnauthorizedException if there is no valid JWT-backed principal
     */
    public static UUID getCurrentUserId() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                throw new UnauthorizedException(ErrorCode.AUTH_NOT_AUTHENTICATED,
                        "No active login session. Send a valid Bearer token in the Authorization header.");
            }
            if (!(auth.getPrincipal() instanceof UserPrincipal principal)) {
                throw new UnauthorizedException(ErrorCode.AUTH_NOT_AUTHENTICATED,
                        "Invalid security principal. Please log in again.");
            }
            return principal.getId();
        } catch (UnauthorizedException e) {
            throw e;
        } catch (Exception e) {
            throw new UnauthorizedException(ErrorCode.AUTH_NOT_AUTHENTICATED,
                    "Could not resolve the current user from the security context.", e);
        }
    }
}
