package caspco.ir.scf.exception;

public class AuthenticationException extends BaseException {

    public AuthenticationException(ErrorCode errorCode) {
        super(errorCode.getMessage(), errorCode.getCode());
    }

    public AuthenticationException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), errorCode.getCode(), cause);
    }

    public AuthenticationException(String message, Integer errorCode) {
        super(message, errorCode);
    }

    public AuthenticationException(String message, Integer errorCode, Throwable cause) {
        super(message, errorCode, cause);
    }
}

