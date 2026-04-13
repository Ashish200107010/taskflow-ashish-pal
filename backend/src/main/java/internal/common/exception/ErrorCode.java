package internal.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Stable, versionable API error identifiers paired with their HTTP status.
 * <p>
 * Clients should branch on {@code code} (the enum constant name in JSON), not on free-form message text.
 * Adding a new constant is backward compatible; renaming or removing one is a breaking API change.
 */
public enum ErrorCode {

    // Configuration / server
    CONFIG_JWT_SECRET_INVALID(HttpStatus.INTERNAL_SERVER_ERROR),
    /** Signing or serializing a JWT failed at runtime (not a validation/parse error on incoming tokens) */
    JWT_ISSUANCE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    /** Database unreachable, connection refused, or transient network failure */
    DATABASE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),

    // Authentication (401)
    AUTH_NOT_AUTHENTICATED(HttpStatus.UNAUTHORIZED),
    AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
    JWT_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED),
    JWT_TOKEN_INVALID(HttpStatus.UNAUTHORIZED),

    // Registration / conflicts (409)
    AUTH_EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT),

    // Authorization (403)
    ACCESS_DENIED(HttpStatus.FORBIDDEN),
    PROJECT_ACCESS_DENIED(HttpStatus.FORBIDDEN),
    TASK_CREATE_FORBIDDEN(HttpStatus.FORBIDDEN),
    TASK_UPDATE_FORBIDDEN(HttpStatus.FORBIDDEN),
    TASK_DELETE_FORBIDDEN(HttpStatus.FORBIDDEN),

    // Not found (404)
    PROJECT_NOT_FOUND(HttpStatus.NOT_FOUND),
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND),

    // Validation / bad input (400)
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    TASK_VALIDATION_INVALID_STATUS(HttpStatus.BAD_REQUEST),
    TASK_VALIDATION_INVALID_PRIORITY(HttpStatus.BAD_REQUEST);

    private final HttpStatus httpStatus;

    ErrorCode(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
