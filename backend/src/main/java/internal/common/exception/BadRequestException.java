package internal.common.exception;

/** Client input or state prevents the operation (HTTP 400); often wraps validation or persistence issues. */
public class BadRequestException extends ApplicationException {

    public BadRequestException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public BadRequestException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
