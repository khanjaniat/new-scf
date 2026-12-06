package caspco.ir.scf.aspect;

import caspco.ir.scf.util.LoggingUtil;
import caspco.ir.scf.util.RequestContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Around("execution(* caspco.ir.scf.controller..*(..))")
    public Object logControllerMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String requestId = RequestContext.getRequestId();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = method.getName();

        // Log request
        logRequest(className, methodName, joinPoint.getArgs(), method.getParameters(), requestId);

        Object result = null;
        Exception exception = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            long executionTime = System.currentTimeMillis() - startTime;
            logResponse(className, methodName, result, exception, executionTime, requestId);
        }
    }

    private void logRequest(String className, String methodName, Object[] args, Parameter[] parameters, String requestId) {
        try {
            StringBuilder logMessage = new StringBuilder();
            logMessage.append("REQUEST");
            logMessage.append(" Class: ").append(className);
            logMessage.append(" Method: ").append(methodName);

            if (args != null && args.length > 0) {
                logMessage.append("  Parameters: ");
                for (int i = 0; i < args.length; i++) {
                    if (args[i] != null) {
                        String paramName = parameters[i].getName();
                        String paramValue = maskParameterValue(parameters[i], args[i]);
                        logMessage.append(paramName).append("=").append(paramValue);
                        if (i < args.length - 1) {
                            logMessage.append(", ");
                        }
                    }
                }
            }

            log.error(objectMapper.writeValueAsString(logMessage));
        } catch (Exception e) {
            log.warn("Error logging request: {}", e.getMessage());
        }
    }

    private void logResponse(String className, String methodName, Object result, Exception exception,
                             long executionTime, String requestId) {
        try {
            StringBuilder logMessage = new StringBuilder();
            logMessage.append("RESPONSE");
            logMessage.append(" Class: ").append(className);
            logMessage.append(" Method: ").append(methodName);
            logMessage.append(" ExecutionTime: ").append(executionTime).append("ms");

            if (exception != null) {
                logMessage.append(" Status: ERROR" );

                logMessage.append(" Exception: ").append(exception.getClass().getSimpleName());
                logMessage.append(" Message: ").append(exception.getMessage());
            } else {
                logMessage.append(" Status: SUCCESS");
                if (result != null) {
                    String resultStr = maskSensitiveData(result);
                    // Limit result length to avoid huge logs
//                    if (resultStr.length() > 500) {
//                        resultStr = resultStr.substring(0, 500) + "... (truncated)";
//                    }
                    logMessage.append(" Result: ").append(resultStr);
                }
            }

            if (exception != null) {
                log.error(objectMapper.writeValueAsString(logMessage));
            } else {
                log.error(objectMapper.writeValueAsString(logMessage));
            }
        } catch (Exception e) {
            log.error("Error logging response: {}", e.getMessage());
        }
    }

    private String maskParameterValue(Parameter parameter, Object value) {
        if (value == null) {
            return "null";
        }

        // Check if parameter has @RequestBody annotation (likely contains sensitive data)
        if (parameter.isAnnotationPresent(RequestBody.class)) {
            return LoggingUtil.maskSensitiveData(value);
        }

        // Check parameter name for sensitive fields
        String paramName = parameter.getName().toLowerCase();
        if (paramName.contains("password") || paramName.contains("token") ||
                paramName.contains("secret") || paramName.contains("otp") ||
                paramName.contains("base64") || paramName.contains("pdfsign")) {
            return LoggingUtil.maskSensitiveData(value);
        }

        if (value instanceof HttpServletRequest req) {
            return formatHttpServletRequestForLog(req);
        }

        return value.toString();
    }


    private static String formatHttpServletRequestForLog(HttpServletRequest req) {
        StringBuilder sb = new StringBuilder();
        sb.append(req.getMethod()).append(' ').append(req.getRequestURI());
        String qs = req.getQueryString();
        if (qs != null && !qs.isEmpty()) {
            sb.append('?').append(qs);
        }
        sb.append(" [contentType=").append(req.getContentType() != null ? req.getContentType() : "-");
        sb.append(", remote=").append(req.getRemoteAddr()).append(']');
        return sb.toString();
    }

    private String maskSensitiveData(Object obj) {
        if (obj == null) {
            return "null";
        }
        try {
            String json = objectMapper.writeValueAsString(obj);
            return LoggingUtil.maskSensitiveData(json);
        } catch (Exception e) {
            return obj.toString();
        }
    }
}

