package caspco.ir.scf.exception;

import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.util.LoggingUtil;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {


    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<BaseResponse<Object>> handleAccessDeniedException(AccessDeniedException ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";
        String requestId = MDC.get("requestId") != null ? MDC.get("requestId") : "N/A";
        
        log.error("EXCEPTION Class: {} Method: {} Type: AccessDeniedException Message: {} Request: {}",
                 className, methodName, ex.getMessage(), request.getDescription(false), ex);
        
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(BaseResponse.error(ErrorCode.FORBIDDEN.getMessage(), ErrorCode.FORBIDDEN.getCode()));
    }


    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<BaseResponse<Object>> handleSpringAuthenticationException(org.springframework.security.core.AuthenticationException ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";
        
        log.error("EXCEPTION Class: {} Method: {} Type: SpringAuthenticationException Message: {} Request: {}",
                 className, methodName, ex.getMessage(), request.getDescription(false), ex);
        
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(BaseResponse.error(ErrorCode.UNAUTHORIZED.getMessage(), ErrorCode.UNAUTHORIZED.getCode()));
    }


    @ExceptionHandler(caspco.ir.scf.exception.AuthenticationException.class)
    public ResponseEntity<BaseResponse<Object>> handleAuthenticationException(caspco.ir.scf.exception.AuthenticationException ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";
        
        log.error("EXCEPTION Class: {} Method: {} ErrorCode: {} Message: {} Request: {}",
                 className, methodName, ex.getErrorCode(), ex.getMessage(),
                request.getDescription(false), ex);
        
        // Use UNAUTHORIZED error code for authentication failures
        Integer errorCode = ex.getErrorCode() != null ? ex.getErrorCode() : ErrorCode.UNAUTHORIZED.getCode();
        String message = ex.getMessage() != null ? ex.getMessage() : ErrorCode.UNAUTHORIZED.getMessage();
        
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(BaseResponse.error(message, errorCode));
    }


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<BaseResponse<Object>> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, WebRequest request) {
        String message = ex.getMessage();
        String userMessage;
        Integer errorCode;

        if (message != null) {
            if (message.contains("unique constraint") && (message.contains("COMPANIES") || message.contains("national_id") || message.contains("COMPANY"))) {
                userMessage = ErrorCode.COMPANY_ALREADY_EXISTS.getMessage();
                errorCode = ErrorCode.COMPANY_ALREADY_EXISTS.getCode();
            } else if (message.contains("unique constraint") && (message.contains("MOBILE") || message.contains("USER") || message.contains("USERNAME"))) {
                userMessage = ErrorCode.MOBILE_ALREADY_EXISTS.getMessage();
                errorCode = ErrorCode.MOBILE_ALREADY_EXISTS.getCode();
            } else if (message.contains("unique constraint")) {
                userMessage = "اطلاعات تکراری است. لطفا مجددا بررسی نمایید.";
                errorCode = ErrorCode.INVALID_REQUEST.getCode();
            } else if (message.contains("foreign key") || message.contains("integrity constraint")) {
                userMessage = "خطا در ذخیره اطلاعات. اطلاعات مرتبط یافت نشد.";
                errorCode = ErrorCode.SAVE_FAILED_INFO_NOT_FOUND.getCode();
            } else {
                userMessage = "خطا در ذخیره اطلاعات. لطفا مجددا تلاش نمایید.";
                errorCode = ErrorCode.SAVE_FAILED_TRY_AGAIN.getCode();
            }
        } else {
            userMessage = "خطا در ذخیره اطلاعات. لطفا مجددا تلاش نمایید.";
            errorCode = ErrorCode.SAVE_FAILED_TRY_AGAIN.getCode();
        }

        log.error("EXCEPTION Type: DataIntegrityViolationException UserMessage: {} Original: {} Request: {}",
                userMessage, message, request.getDescription(false), ex);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error(userMessage, errorCode));
    }

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<BaseResponse<Object>> handleBaseException(BaseException ex, WebRequest request) {
        // Origin is already logged at ERROR in BaseException constructor (class, method, line, message, code).
        log.debug("BaseException mapped to HTTP: errorCode={} request={}",
                ex.getErrorCode(), request.getDescription(false));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error(ex.getMessage(), ex.getErrorCode()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<BaseResponse<Object>> handleRuntimeException(RuntimeException ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";
        String requestId = MDC.get("requestId") != null ? MDC.get("requestId") : "N/A";
        
        log.error("EXCEPTION Class: {} | Method: {}  Type: RuntimeException Message: {} | Request: {}",  className, methodName, ex.getMessage(), request.getDescription(false), ex);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error(ex.getMessage(), 1251));
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponse<Object>> handleValidationExceptions(
            MethodArgumentNotValidException ex, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        String firstErrorMessage = null;
        for (var error : ex.getBindingResult().getAllErrors()) {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
            // Get the first error message to return to user
            if (firstErrorMessage == null) {
                firstErrorMessage = errorMessage;
            }
        }
        
        String maskedErrors = LoggingUtil.maskSensitiveData(errors.toString());
        String requestId = MDC.get("requestId") != null ? MDC.get("requestId") : "N/A";
        log.error("EXCEPTION  Type: MethodArgumentNotValidException Errors: {} | Request: {}",
                 maskedErrors, request.getDescription(false), ex);
        
        // Return the actual validation error message with errorCode 1260
        String message = firstErrorMessage != null ? firstErrorMessage : ErrorCode.VALIDATION_FAILED.getMessage();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error(message, ErrorCode.VALIDATION_FAILED.getCode()));
    }


    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<BaseResponse<Object>> handleConstraintViolationException(
            ConstraintViolationException ex, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        String firstErrorMessage = null;
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String propertyPath = violation.getPropertyPath().toString();
            String errorMessage = violation.getMessage();
            errors.put(propertyPath, errorMessage);
            // Get the first error message to return to user
            if (firstErrorMessage == null) {
                firstErrorMessage = errorMessage;
            }
        }
        
        String maskedErrors = LoggingUtil.maskSensitiveData(errors.toString());
        String requestId = MDC.get("requestId") != null ? MDC.get("requestId") : "N/A";
        log.error("EXCEPTION Type: ConstraintViolationException Errors: {} Request: {}",
                 maskedErrors, request.getDescription(false), ex);
        
        // Return the actual validation error message with errorCode 1260
        String message = firstErrorMessage != null ? firstErrorMessage : ErrorCode.VALIDATION_FAILED.getMessage();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error(message, ErrorCode.VALIDATION_FAILED.getCode()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponse<Object>> handleGenericException(Exception ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";
        String requestId = MDC.get("requestId") != null ? MDC.get("requestId") : "N/A";
        
        log.error("EXCEPTION  Class: {} Method: {} Type: {} Message: {} Request: {}",
                 className, methodName, ex.getClass().getSimpleName(), ex.getMessage(),
                request.getDescription(false), ex);
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.error(ErrorCode.UNEXPECTED_ERROR.getMessage(), ErrorCode.UNEXPECTED_ERROR.getCode()));
    }


    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<BaseResponse<Object>> handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";
        
        log.error("EXCEPTION Class: {}  Method: {}  Type: HttpMediaTypeNotSupportedException  Message: {}  Request: {}",
                 className, methodName, ex.getMessage(), request.getDescription(false), ex);
        
        String message = "Unsupported media type. Expected: multipart/form-data, but received: " + 
                        (ex.getContentType() != null ? ex.getContentType() : "unknown");
        
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(BaseResponse.error(message, ErrorCode.INVALID_REQUEST.getCode()));
    }


    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<BaseResponse<Object>> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex, WebRequest request) {
        String className = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getClassName() : "Unknown";
        String methodName = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0].getMethodName() : "Unknown";

        log.error("EXCEPTION  Class: {}  Method: {}  Type: MaxUploadSizeExceededException  Message: {}  Request: {}",
                 className, methodName, ex.getMessage(), request.getDescription(false), ex);

        String message = "File size exceeds the maximum allowed limit. " + ex.getMessage();
        
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(BaseResponse.error(message, ErrorCode.INVALID_REQUEST.getCode()));
    }
}

