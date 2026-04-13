package internal.auth.Utils;

import internal.common.auth.JwtAuthFailureKind;
import internal.common.exception.ApplicationException;
import internal.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/**
 * Signs and verifies JWT access tokens using HMAC-SHA256 ({@link SignatureAlgorithm#HS256}).
 * <p>
 * Claims include subject (user id), {@code user_id}, and {@code email} so the
 * {@link JwtAuthenticationFilter} can load {@link org.springframework.security.core.userdetails.UserDetails}
 * by email. Secret length and expiry come from {@code app.jwt.secret} and {@code app.jwt.expiration-hours}.
 * <p>
 * Parsing for incoming requests uses {@link #tryParseToken(String)} and intentionally returns empty on failure
 * so the filter can skip invalid tokens without involving {@code @ControllerAdvice}.
 */
@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    private final Key key;
    private final long expiryMillis;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expiration-hours:24}") long expiryHours) {
        try {
            if (secret == null || secret.length() < 32) {
                throw new ApplicationException(ErrorCode.CONFIG_JWT_SECRET_INVALID,
                        "Application property app.jwt.secret must be set and at least 32 characters long.");
            }
            this.key = Keys.hmacShaKeyFor(secret.getBytes());
            this.expiryMillis = expiryHours * 3600 * 1000;
        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            throw new ApplicationException(ErrorCode.CONFIG_JWT_SECRET_INVALID,
                    "Failed to initialize JWT signing key from app.jwt.secret.", e);
        }
    }

    /**
     * Creates a signed access token. Does not use the database; failures here are configuration or crypto related.
     */
    public String generateToken(UUID userId, String email) {
        if (userId == null) {
            throw new ApplicationException(ErrorCode.JWT_ISSUANCE_FAILED,
                    "Cannot issue token: user id is missing.");
        }
        if (email == null || email.isBlank()) {
            throw new ApplicationException(ErrorCode.JWT_ISSUANCE_FAILED,
                    "Cannot issue token: email claim is missing.");
        }
        try {
            Instant now = Instant.now();
            return Jwts.builder()
                    .setSubject(userId.toString())
                    .claim("user_id", userId.toString())
                    .claim("email", email)
                    .setIssuedAt(Date.from(now))
                    .setExpiration(Date.from(now.plusMillis(expiryMillis)))
                    .signWith(key, SignatureAlgorithm.HS256)
                    .compact();
        } catch (SecurityException  e) {
            log.error("JWT signing failed (security/crypto)", e);
            throw new ApplicationException(ErrorCode.JWT_ISSUANCE_FAILED,
                    "Could not sign the access token. Verify app.jwt.secret and JVM security providers.", e);
        } catch (IllegalArgumentException e) {
            log.error("JWT build failed (invalid claims or algorithm)", e);
            throw new ApplicationException(ErrorCode.JWT_ISSUANCE_FAILED,
                    "Could not build the access token due to invalid token data.", e);
        } catch (Exception e) {
            log.error("Unexpected error while issuing JWT", e);
            throw new ApplicationException(ErrorCode.JWT_ISSUANCE_FAILED,
                    "Could not generate access token. Please try again.", e);
        }
    }

    /**
     * Parses a bearer token string and classifies failures (expired vs invalid vs empty) for API error responses.
     */
    public BearerTokenParseResult parseBearerToken(String token) {
        if (token == null || token.isBlank()) {
            return BearerTokenParseResult.failure(JwtAuthFailureKind.BEARER_TOKEN_EMPTY);
        }
        try {
            Jws<Claims> jws = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
            return BearerTokenParseResult.success(jws);
        } catch (ExpiredJwtException e) {
            log.debug("JWT expired: {}", e.getMessage());
            return BearerTokenParseResult.failure(JwtAuthFailureKind.TOKEN_EXPIRED);
        } catch (JwtException e) {
            log.debug("JWT invalid or malformed: {}", e.getMessage());
            return BearerTokenParseResult.failure(JwtAuthFailureKind.TOKEN_INVALID);
        } catch (Exception e) {
            log.warn("Unexpected error parsing JWT: {}", e.getMessage());
            return BearerTokenParseResult.failure(JwtAuthFailureKind.TOKEN_INVALID);
        }
    }

    /**
     * Parses the token for the security filter. Does not throw user-facing exceptions
     * (filter runs outside {@code @ControllerAdvice}).
     */
    public Optional<Jws<Claims>> tryParseToken(String token) {
        return parseBearerToken(token).claimsOptional();
    }
}
