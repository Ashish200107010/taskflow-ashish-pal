package internal.auth.Utils;

import internal.auth.Service.CustomUserDetailsService;
import internal.common.auth.JwtAuthFailureKind;
import internal.common.auth.JwtAuthRequestAttributes;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet filter that runs once per request: reads {@code Authorization: Bearer &lt;jwt&gt;}, validates the token,
 * and populates {@link SecurityContextHolder} when the JWT is valid and the user loads successfully.
 * <p>
 * Invalid or missing tokens do not abort the chain here; {@link org.springframework.security.web.SecurityFilterChain}
 * later returns 401 for protected routes if no authentication was established. This keeps behavior consistent
 * with stateless REST clients.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (log.isDebugEnabled()) {
            log.debug("=== JWT filter ===");
            log.debug("Request path: {}", request.getRequestURI());
            if (!StringUtils.hasText(header)) {
                log.debug("Authorization: missing");
            } else if (!header.startsWith("Bearer ")) {
                log.debug("Authorization: present (not Bearer scheme)");
            } else {
                log.debug("Authorization: Bearer token present");
            }
        }

        if (!StringUtils.hasText(header)) {
            request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, JwtAuthFailureKind.NO_AUTHORIZATION_HEADER);
        } else if (!header.startsWith("Bearer ")) {
            request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, JwtAuthFailureKind.NOT_BEARER_SCHEME);
        } else {
            String token = header.substring(7).trim();
            BearerTokenParseResult parsed = jwtUtil.parseBearerToken(token);
            if (!parsed.isSuccess()) {
                request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, parsed.failureKind());
            } else {
                try {
                    Claims claims = parsed.claimsOrThrow().getBody();
                    String email = claims.get("email", String.class);
                    if (email == null || email.isBlank()) {
                        request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, JwtAuthFailureKind.TOKEN_INVALID);
                    } else if (SecurityContextHolder.getContext().getAuthentication() == null) {
                        try {
                            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                            UsernamePasswordAuthenticationToken auth =
                                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                            request.removeAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND);
                        } catch (UsernameNotFoundException ex) {
                            log.debug("JWT email not found in database: {}", email);
                            SecurityContextHolder.clearContext();
                            request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, JwtAuthFailureKind.USER_NOT_FOUND);
                        } catch (Exception ex) {
                            log.warn("Could not establish security context from JWT (user lookup): {}", ex.getMessage());
                            SecurityContextHolder.clearContext();
                            request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, JwtAuthFailureKind.USER_LOOKUP_FAILED);
                        }
                    }
                } catch (Exception ex) {
                    log.debug("Failed reading JWT claims: {}", ex.getMessage());
                    SecurityContextHolder.clearContext();
                    request.setAttribute(JwtAuthRequestAttributes.JWT_FAILURE_KIND, JwtAuthFailureKind.TOKEN_INVALID);
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
