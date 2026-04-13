package internal.auth.Utils;

import internal.common.auth.JwtAuthFailureKind;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Claims;

import java.util.Optional;

/**
 * Outcome of parsing a raw bearer token string (after the {@code Bearer } prefix).
 */
public final class BearerTokenParseResult {

    private final Jws<Claims> claims;
    private final JwtAuthFailureKind failureKind;

    private BearerTokenParseResult(Jws<Claims> claims, JwtAuthFailureKind failureKind) {
        this.claims = claims;
        this.failureKind = failureKind;
    }

    public static BearerTokenParseResult success(Jws<Claims> claims) {
        return new BearerTokenParseResult(claims, null);
    }

    public static BearerTokenParseResult failure(JwtAuthFailureKind failureKind) {
        return new BearerTokenParseResult(null, failureKind);
    }

    public boolean isSuccess() {
        return claims != null;
    }

    public Optional<Jws<Claims>> claimsOptional() {
        return Optional.ofNullable(claims);
    }

    public JwtAuthFailureKind failureKind() {
        return failureKind;
    }

    public Jws<Claims> claimsOrThrow() {
        return claims;
    }
}
