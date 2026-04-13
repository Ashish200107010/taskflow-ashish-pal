package internal.common.exception;

/** Referenced id does not exist or is not visible in this bounded context (HTTP 404). */
public class ResourceNotFoundException extends ApplicationException {

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
