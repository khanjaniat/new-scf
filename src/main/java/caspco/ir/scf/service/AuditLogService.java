package caspco.ir.scf.service;

import caspco.ir.scf.model.AuditLog;
import caspco.ir.scf.repository.AuditLogRepository;
import caspco.ir.scf.util.LoggingUtil;
import caspco.ir.scf.util.RequestContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;


    public void logAuditEvent(String actionType, String status, BigDecimal userId, String username,
                             HttpServletRequest request, String errorMessage) {
        logAuditEvent(actionType, status, userId, username, request, errorMessage, null);
    }


    public void logAuditEvent(String actionType, String status, BigDecimal userId, String username,
                             HttpServletRequest request, String errorMessage, String requestBody) {
        // Extract metadata while request is still valid - async runs after response, request gets recycled
        String ipAddress = request != null ? getClientIpAddress(request) : null;
        String userAgent = request != null ? request.getHeader("User-Agent") : null;
        String requestMethod = request != null ? request.getMethod() : null;
        String requestUrl = request != null ? request.getRequestURI() : null;
        logAuditEventAsync(actionType, status, userId, username, ipAddress, userAgent, requestMethod, requestUrl,
                errorMessage, requestBody);
    }


    @Async
    @Transactional
    public void logAuditEventAsync(String actionType, String status, BigDecimal userId, String username,
                                  String ipAddress, String userAgent, String requestMethod, String requestUrl,
                                  String errorMessage, String requestBody) {
        try {
            // Mask sensitive data in request body
            String maskedRequestBody = null;
            if (requestBody != null && !requestBody.isEmpty()) {
                maskedRequestBody = LoggingUtil.maskSensitiveData(requestBody);
                // Limit request body length to avoid database issues (CLOB can be large, but we'll limit to 10MB)
//                if (maskedRequestBody.length() > 10_000_000) {
//                    maskedRequestBody = maskedRequestBody.substring(0, 10_000_000) + "... (truncated)";
//                }
            }

            AuditLog auditLog = AuditLog.builder()
                    .actionType(actionType)
                    .status(status)
                    .userId(userId)
                    .username(username)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .requestMethod(requestMethod)
                    .requestUrl(requestUrl)
                    .errorMessage(errorMessage)
                    .requestId(RequestContext.getRequestId())
                    .requestBody(maskedRequestBody)
                    .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log saved: {}  User: {}  Status: {}", actionType, username, status);
        } catch (Exception e) {
            // Don't let audit logging failures break the main flow
            log.error("Failed to save audit log: {}", e.getMessage(), e);
        }
    }


    public void logLoginSuccess(BigDecimal userId, String username, HttpServletRequest request) {
        logAuditEvent("LOGIN", "SUCCESS", userId, username, request, null);
    }


    public void logLoginFailure(String username, HttpServletRequest request, String errorMessage) {
        logAuditEvent("LOGIN_FAILED", "FAILED", null, username, request, errorMessage);
    }


    public void logOtpLoginSuccess(BigDecimal userId, String username, HttpServletRequest request) {
        logAuditEvent("LOGIN_OTP", "SUCCESS", userId, username, request, null);
    }


    public void logOtpLoginFailure(String username, HttpServletRequest request, String errorMessage) {
        logAuditEvent("LOGIN_OTP_FAILED", "FAILED", null, username, request, errorMessage);
    }


    public void logLogout(BigDecimal userId, String username, HttpServletRequest request) {
        logAuditEvent("LOGOUT", "SUCCESS", userId, username, request, null);
    }


    public void logRefreshToken(BigDecimal userId, String username, HttpServletRequest request, String status) {
        logAuditEvent("REFRESH_TOKEN", status, userId, username, request, null);
    }


    private String getClientIpAddress(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("X-Real-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getRemoteAddr();
        }

        // If multiple IPs are present (comma-separated), take the first one
        if (ipAddress != null && ipAddress.contains(",")) {
            ipAddress = ipAddress.split(",")[0].trim();
        }

        return ipAddress;
    }
}

