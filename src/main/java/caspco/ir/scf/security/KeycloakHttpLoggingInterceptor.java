package caspco.ir.scf.security;

import caspco.ir.scf.monitor.ExternalServiceNameResolver;
import caspco.ir.scf.monitor.HttpCallDirection;
import caspco.ir.scf.monitor.HttpCallEvent;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import caspco.ir.scf.util.LoggingUtil;
import caspco.ir.scf.util.RequestContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Slf4j
@RequiredArgsConstructor
public class KeycloakHttpLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final int MAX_BODY_LOG_LENGTH = 2_000;

    private final HttpCallMetricsCollector metricsCollector;

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution
    ) throws IOException {
        long startTime = System.currentTimeMillis();
        String method = request.getMethod().name();
        String uri = request.getURI().toString();

        log.info("KEYCLOAK REQUEST Method: {} URI: {}", method, uri);
        if (body != null && body.length > 0) {
            log.info("KEYCLOAK REQUEST Body: {}", truncate(new String(body, StandardCharsets.UTF_8)));
        }

        try {
            ClientHttpResponse response = execution.execute(request, body);
            long executionTime = System.currentTimeMillis() - startTime;
            String responseBody = readResponseBody(response);
            int httpStatus = response.getStatusCode().value();

            log.info(
                    "KEYCLOAK RESPONSE Status: {} ExecutionTime: {}ms URI: {} Body: {}",
                    httpStatus,
                    executionTime,
                    uri,
                    truncate(responseBody)
            );
            recordOutboundCall(method, uri, httpStatus, executionTime, responseBody, null);
            return response;
        } catch (IOException e) {
            long executionTime = System.currentTimeMillis() - startTime;
            log.warn(
                    "KEYCLOAK RESPONSE FAILED URI: {} ExecutionTime: {}ms Error: {}",
                    uri,
                    executionTime,
                    e.getMessage()
            );
            recordOutboundCall(method, uri, 0, executionTime, null, e);
            throw e;
        }
    }

    private void recordOutboundCall(
            String method,
            String uri,
            int httpStatus,
            long durationMs,
            String responseBody,
            Throwable error
    ) {
        boolean success = httpStatus >= 200 && httpStatus < 300;
        String errorMessage = null;
        if (!success) {
            if (responseBody != null && !responseBody.isBlank()) {
                errorMessage = truncate(LoggingUtil.maskSensitiveData(responseBody));
            } else if (error != null) {
                errorMessage = error.getMessage();
            }
        }

        HttpCallEvent event = new HttpCallEvent(
                Instant.now(),
                HttpCallDirection.OUTBOUND,
                "Keycloak",
                method,
                method + " " + ExternalServiceNameResolver.sanitizeUrl(uri),
                httpStatus,
                durationMs,
                success,
                errorMessage,
                null,
                RequestContext.getRequestId()
        );
        metricsCollector.record(event);
    }

    private static String readResponseBody(ClientHttpResponse response) {
        try {
            return new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "<unreadable>";
        }
    }

    private static String truncate(String value) {
        if (value == null) {
            return "";
        }
        if (value.length() <= MAX_BODY_LOG_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_BODY_LOG_LENGTH) + "...";
    }
}
