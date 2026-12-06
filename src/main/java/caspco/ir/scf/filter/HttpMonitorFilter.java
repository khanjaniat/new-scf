package caspco.ir.scf.filter;

import caspco.ir.scf.monitor.HttpCallDirection;
import caspco.ir.scf.monitor.HttpCallEvent;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import caspco.ir.scf.util.RequestContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class HttpMonitorFilter extends OncePerRequestFilter {

    private static final String INBOUND_SERVICE = "SCF";

    private final HttpCallMetricsCollector metricsCollector;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        if (isAsyncDispatch(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        ContentCachingResponseWrapper cachingResponse = resolveCachingResponse(response);
        boolean wrappedHere = cachingResponse != response;

        long startTime = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, cachingResponse);
        } finally {
            long durationMs = System.currentTimeMillis() - startTime;
            recordInboundCall(request, cachingResponse, durationMs);
            if (wrappedHere) {
                cachingResponse.copyBodyToResponse();
            }
        }
    }

    private ContentCachingResponseWrapper resolveCachingResponse(HttpServletResponse response) {
        if (response instanceof ContentCachingResponseWrapper cachingResponse) {
            return cachingResponse;
        }
        return new ContentCachingResponseWrapper(response);
    }

    private void recordInboundCall(
            HttpServletRequest request,
            ContentCachingResponseWrapper response,
            long durationMs
    ) {
        int httpStatus = response.getStatus();
        ParsedResponseBody parsedBody = parseResponseBody(response);

        boolean success = httpStatus >= 200 && httpStatus < 300;
        if (parsedBody.success() != null && !parsedBody.success()) {
            success = false;
        }
        if (httpStatus >= 400) {
            success = false;
        }

        String errorMessage = success ? null : parsedBody.message();
        Integer errorCode = success ? null : parsedBody.errorCode();

        HttpCallEvent event = new HttpCallEvent(
                Instant.now(),
                HttpCallDirection.INBOUND,
                INBOUND_SERVICE,
                request.getMethod(),
                buildTarget(request),
                httpStatus,
                durationMs,
                success,
                errorMessage,
                errorCode,
                RequestContext.getRequestId()
        );
        metricsCollector.record(event);
    }

    private String buildTarget(HttpServletRequest request) {
        return request.getMethod() + " " + request.getRequestURI();
    }

    private ParsedResponseBody parseResponseBody(ContentCachingResponseWrapper response) {
        String contentType = response.getContentType();
        if (contentType == null || !contentType.contains("application/json")) {
            return ParsedResponseBody.empty();
        }

        byte[] content = response.getContentAsByteArray();
        if (content.length == 0) {
            return ParsedResponseBody.empty();
        }

        try {
            String body = new String(content, StandardCharsets.UTF_8);
            JsonNode root = objectMapper.readTree(body);
            Boolean success = null;
            if (root.has("success") && !root.get("success").isNull()) {
                success = root.get("success").asBoolean();
            }

            String message = null;
            if (root.has("message") && !root.get("message").isNull()) {
                message = root.get("message").asText();
            }

            Integer errorCode = null;
            if (root.has("errorCode") && !root.get("errorCode").isNull()) {
                errorCode = root.get("errorCode").asInt();
            }

            return new ParsedResponseBody(success, message, errorCode);
        } catch (Exception e) {
            log.debug("Could not parse inbound response as BaseResponse: {}", e.getMessage());
            return ParsedResponseBody.empty();
        }
    }

    private record ParsedResponseBody(Boolean success, String message, Integer errorCode) {
        private static ParsedResponseBody empty() {
            return new ParsedResponseBody(null, null, null);
        }
    }
}
