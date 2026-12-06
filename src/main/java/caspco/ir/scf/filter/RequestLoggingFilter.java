package caspco.ir.scf.filter;

import caspco.ir.scf.util.LoggingUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(2) // Run after RequestIdFilter
@Slf4j
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        if (isAsyncDispatch(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        long startTime = System.currentTimeMillis();
        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            long executionTime = System.currentTimeMillis() - startTime;
            logRequest(wrappedRequest);
            logResponse(wrappedResponse, executionTime);
            wrappedResponse.copyBodyToResponse();
        }
    }

    private void logRequest(ContentCachingRequestWrapper request) {
        StringBuilder logMessage = new StringBuilder();
        logMessage.append("REQUEST ");
        logMessage.append("Method: ").append(request.getMethod()).append(" ");
        logMessage.append("URI: ").append(request.getRequestURI()).append(" ");
        logMessage.append("Query: ").append(request.getQueryString() != null ? request.getQueryString() : "").append(" ");

        String contentType = request.getContentType();
        if (contentType != null && contentType.contains("application/json")) {
            byte[] content = request.getContentAsByteArray();
            if (content.length > 0) {
                String body = new String(content, StandardCharsets.UTF_8);
                String maskedBody = LoggingUtil.maskSensitiveData(body);
                logMessage.append("Body: ").append(maskedBody);
            }
        }

        log.info(logMessage.toString());
    }

    private void logResponse(ContentCachingResponseWrapper response, long executionTime) {
        StringBuilder logMessage = new StringBuilder();
        logMessage.append("HTTP RESPONSE ");
        logMessage.append("Status: ").append(response.getStatus()).append("  ");
        logMessage.append("ExecutionTime: ").append(executionTime).append("ms ");

        String contentType = response.getContentType();
        if (contentType != null && contentType.contains("application/json")) {
            byte[] content = response.getContentAsByteArray();
            if (content.length > 0) {
                String body = new String(content, StandardCharsets.UTF_8);
                String maskedBody = LoggingUtil.maskSensitiveData(body);
                // Limit body length to avoid huge logs
//                if (maskedBody.length() > 500) {
//                    maskedBody = maskedBody.substring(0, 500) + "... (truncated)";
//                }
                logMessage.append("Body: ").append(maskedBody);
            }
        }

        log.info(logMessage.toString());
    }
}

