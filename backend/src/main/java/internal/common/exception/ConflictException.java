package internal.common.exception;

/** Business rule conflict with current server state (HTTP 409), e.g. duplicate unique key. */
public class ConflictException extends ApplicationException {

    public ConflictException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public ConflictException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
