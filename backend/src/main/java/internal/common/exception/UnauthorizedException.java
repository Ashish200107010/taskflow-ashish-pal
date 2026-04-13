package internal.common.exception;

/** Missing or invalid credentials / principal (HTTP 401). */
public class UnauthorizedException extends ApplicationException {

    public UnauthorizedException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public UnauthorizedException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
