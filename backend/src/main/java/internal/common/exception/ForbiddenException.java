package internal.common.exception;

/** Authenticated user may not perform this action (HTTP 403), e.g. not the project owner. */
public class ForbiddenException extends ApplicationException {

    public ForbiddenException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
