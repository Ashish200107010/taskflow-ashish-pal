package internal.common.auth;

import internal.common.exception.ErrorCode;

/**
 * Why JWT-based authentication did not produce a {@link org.springframework.security.core.Authentication}
 * for this request. Stored as a request attribute so {@link internal.common.exception.RestAuthenticationEntryPoint}
 * can return a precise API message instead of Spring Security's generic phrase.
 */
public enum JwtAuthFailureKind {

    NO_AUTHORIZATION_HEADER(
            ErrorCode.AUTH_NOT_AUTHENTICATED,
            "No Authorization header was sent. Use: Authorization: Bearer <access_token>"),

    NOT_BEARER_SCHEME(
            ErrorCode.AUTH_NOT_AUTHENTICATED,
            "The Authorization header must use the Bearer scheme. Example: Authorization: Bearer <access_token>"),

    BEARER_TOKEN_EMPTY(
            ErrorCode.JWT_TOKEN_INVALID,
            "The Bearer token is empty. Paste a non-empty access token after \"Bearer \"."),

    TOKEN_EXPIRED(
            ErrorCode.JWT_TOKEN_EXPIRED,
            "The access token has expired. Log in again to obtain a new token."),

    TOKEN_INVALID(
            ErrorCode.JWT_TOKEN_INVALID,
            "The access token is invalid, malformed, or could not be verified. Log in again or check the token."),

    USER_NOT_FOUND(
            ErrorCode.AUTH_NOT_AUTHENTICATED,
            "No user account matches the email in this token. Log in again with a valid account."),

    USER_LOOKUP_FAILED(
            ErrorCode.AUTH_NOT_AUTHENTICATED,
            "The user for this token could not be loaded. Try logging in again.");

    private final ErrorCode errorCode;
    private final String message;

    JwtAuthFailureKind(ErrorCode errorCode, String message) {
        this.errorCode = errorCode;
        this.message = message;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public String getMessage() {
        return message;
    }
}
