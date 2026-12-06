package caspco.ir.scf.exception;

import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.Optional;

@Getter
public class BaseException extends RuntimeException {

    private static final Logger log = LoggerFactory.getLogger(BaseException.class);

    private final Integer errorCode;

    public BaseException(String message, Integer errorCode) {
        super(message);
        this.errorCode = errorCode;
        logThrowSite(message, errorCode, null, null);
    }


    public BaseException(String message, Integer errorCode, String logDetail) {
        super(message);
        this.errorCode = errorCode;
        logThrowSite(message, errorCode, null, logDetail);
    }

    public BaseException(String message, Integer errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        logThrowSite(message, errorCode, cause, null);
    }

    public BaseException(String message, Integer errorCode, Throwable cause, String logDetail) {
        super(message, cause);
        this.errorCode = errorCode;
        logThrowSite(message, errorCode, cause, logDetail);
    }

    private static void logThrowSite(String message, Integer errorCode, Throwable cause, String logDetail) {
        boolean hasCtx = logDetail != null && !logDetail.isBlank();
        try {
            Optional<StackWalker.StackFrame> origin = StackWalker.getInstance()
                    .walk(stream -> stream
                            .dropWhile(f -> isExceptionHierarchyFrame(f.getClassName()))
                            .findFirst());
            String className = origin.map(StackWalker.StackFrame::getClassName).orElse("unknown");
            String methodName = origin.map(StackWalker.StackFrame::getMethodName).orElse("unknown");
            int lineNumber = origin.map(StackWalker.StackFrame::getLineNumber).orElse(0);
            String requestId = MDC.get("requestId");
            if (requestId != null) {
                if (cause != null) {
                    if (hasCtx) {
                        log.error("BaseException requestId={} at {}.{} (line {}) errorCode={} message={} ctx={}",
                                requestId, className, methodName, lineNumber, errorCode, message, logDetail, cause);
                    } else {
                        log.error("BaseException requestId={} at {}.{} (line {}) errorCode={} message={}",
                                requestId, className, methodName, lineNumber, errorCode, message, cause);
                    }
                } else if (hasCtx) {
                    log.error("BaseException requestId={} at {}.{} (line {}) errorCode={} message={} ctx={}",
                            requestId, className, methodName, lineNumber, errorCode, message, logDetail);
                } else {
                    log.error("BaseException requestId={} at {}.{} (line {}) errorCode={} message={}",
                            requestId, className, methodName, lineNumber, errorCode, message);
                }
            } else if (cause != null) {
                if (hasCtx) {
                    log.error("BaseException at {}.{} (line {}) errorCode={} message={} ctx={}",
                            className, methodName, lineNumber, errorCode, message, logDetail, cause);
                } else {
                    log.error("BaseException at {}.{} (line {}) errorCode={} message={}",
                            className, methodName, lineNumber, errorCode, message, cause);
                }
            } else if (hasCtx) {
                log.error("BaseException at {}.{} (line {}) errorCode={} message={} ctx={}",
                        className, methodName, lineNumber, errorCode, message, logDetail);
            } else {
                log.error("BaseException at {}.{} (line {}) errorCode={} message={}",
                        className, methodName, lineNumber, errorCode, message);
            }
        } catch (Exception loggingFailure) {
            if (hasCtx) {
                log.error("BaseException errorCode={} message={} ctx={} (origin logging failed: {})",
                        errorCode, message, logDetail, loggingFailure.toString());
            } else {
                log.error("BaseException errorCode={} message={} (origin logging failed: {})",
                        errorCode, message, loggingFailure.toString());
            }
        }
    }


    private static boolean isExceptionHierarchyFrame(String className) {
        if (!className.startsWith("caspco.ir.scf")) {
            return false;
        }
        try {
            Class<?> c = Class.forName(className);
            return BaseException.class.isAssignableFrom(c);
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
