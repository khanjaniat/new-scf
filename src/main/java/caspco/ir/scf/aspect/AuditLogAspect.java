package caspco.ir.scf.aspect;

import caspco.ir.scf.service.AuditLogService;
import caspco.ir.scf.util.SecurityContextUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditLogAspect {

    private final AuditLogService auditLogService;
    private final SecurityContextUtil securityContextUtil;
    private final ObjectMapper objectMapper;


    @Around("@within(org.springframework.web.bind.annotation.RestController)")
    public Object logRestControllerMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = getHttpServletRequest();
        if (request == null) {
            return joinPoint.proceed();
        }

        String actionType = buildActionType(joinPoint);

        Long userIdLong = securityContextUtil.getCurrentUserId(request);
        BigDecimal userId = userIdLong != null ? BigDecimal.valueOf(userIdLong) : null;
        String username = securityContextUtil.getCurrentUsername(request);

        String status = "SUCCESS";
        String errorMessage = null;

        try {
            Object result = joinPoint.proceed();
            String requestBody = resolveAuditRequestBody(joinPoint, request);
            auditLogService.logAuditEvent(
                    actionType,
                    status,
                    userId,
                    username,
                    request,
                    errorMessage,
                    requestBody
            );
            return result;
        } catch (Throwable throwable) {
            status = "FAILED";
            errorMessage = throwable.getMessage();
            if (errorMessage != null && errorMessage.length() > 1000) {
                errorMessage = errorMessage.substring(0, 997) + "...";
            }
            String requestBody = resolveAuditRequestBody(joinPoint, request);
            auditLogService.logAuditEvent(
                    actionType,
                    status,
                    userId,
                    username,
                    request,
                    errorMessage,
                    requestBody
            );
            throw throwable;
        }
    }


    private static final int ACTION_TYPE_MAX_LEN = 50;

    private String buildActionType(ProceedingJoinPoint joinPoint) {
        String methodName = joinPoint.getSignature().getName();
        if (methodName.length() > ACTION_TYPE_MAX_LEN) {
            return methodName.substring(0, ACTION_TYPE_MAX_LEN - 3) + "...";
        }
        return methodName;
    }


    private HttpServletRequest getHttpServletRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                return attributes.getRequest();
            }
        } catch (Exception e) {
            log.debug("Could not get HttpServletRequest from RequestContextHolder: {}", e.getMessage());
        }
        return null;
    }


    private String resolveAuditRequestBody(ProceedingJoinPoint joinPoint, HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String contentType = request.getContentType();
        if (contentType != null && contentType.toLowerCase().contains("multipart/")) {
            String multipartPayload = buildMultipartAuditPayload(joinPoint);
            if (multipartPayload != null && !multipartPayload.isBlank()) {
                return multipartPayload;
            }
        }
        return extractRequestBody(request);
    }

    private String buildMultipartAuditPayload(ProceedingJoinPoint joinPoint) {
        try {
            Map<String, Object> root = new LinkedHashMap<>();
            List<Map<String, Object>> fileMetas = new ArrayList<>();

            for (Object arg : joinPoint.getArgs()) {
                if (shouldSkipAuditArg(arg)) {
                    continue;
                }
                if (arg instanceof MultipartFile mf) {
                    fileMetas.add(multipartFileMeta(mf));
                    continue;
                }
                if (arg instanceof List<?> list && list.stream().anyMatch(o -> o instanceof MultipartFile)) {
                    for (Object o : list) {
                        if (o instanceof MultipartFile mf) {
                            fileMetas.add(multipartFileMeta(mf));
                        } else {
                            fileMetas.add(Map.of("empty", o == null));
                        }
                    }
                    continue;
                }
                String key = uniqueJsonKey(root, arg.getClass().getSimpleName());
                root.put(key, arg);
            }

            if (!fileMetas.isEmpty()) {
                root.put("files", fileMetas);
            }

            if (root.isEmpty()) {
                return null;
            }
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            log.debug("Could not build multipart audit payload: {}", e.getMessage());
            return null;
        }
    }

    private static String uniqueJsonKey(Map<String, Object> root, String base) {
        if (!root.containsKey(base)) {
            return base;
        }
        int i = 2;
        while (root.containsKey(base + "_" + i)) {
            i++;
        }
        return base + "_" + i;
    }

    private static Map<String, Object> multipartFileMeta(MultipartFile mf) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("originalFilename", mf.getOriginalFilename());
        m.put("size", mf.getSize());
        m.put("contentType", mf.getContentType());
        m.put("empty", mf.isEmpty());
        return m;
    }

    private static boolean shouldSkipAuditArg(Object arg) {
        if (arg == null) {
            return true;
        }
        if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
            return true;
        }
        if (arg instanceof BindingResult) {
            return true;
        }
        return arg instanceof Pageable;
    }


    private String extractRequestBody(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        try {
            if (request instanceof ContentCachingRequestWrapper wrappedRequest) {
                byte[] content = wrappedRequest.getContentAsByteArray();
                if (content != null && content.length > 0) {
                    String ct = wrappedRequest.getContentType();
                    if (ct != null && (ct.contains("application/json")
                            || ct.contains("application/x-www-form-urlencoded")
                            || ct.contains("multipart/form-data"))) {
                        String body = new String(content, StandardCharsets.UTF_8);
                        if (!body.trim().isEmpty()) {
                            return body;
                        }
                    }
                }
            } else {
                log.debug("Request is not wrapped with ContentCachingRequestWrapper, cannot read body");
            }
        } catch (Exception e) {
            log.debug("Could not extract request body: {}", e.getMessage());
        }

        return null;
    }
}
