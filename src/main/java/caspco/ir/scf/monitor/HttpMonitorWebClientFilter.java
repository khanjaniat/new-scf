package caspco.ir.scf.monitor;

import caspco.ir.scf.util.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class HttpMonitorWebClientFilter implements ExchangeFilterFunction {

    public static final String SKIP_ATTRIBUTE = "http.monitor.skip";

    private final HttpCallMetricsCollector metricsCollector;

    @Override
    public Mono<ClientResponse> filter(ClientRequest request, ExchangeFunction next) {
        if (Boolean.TRUE.equals(request.attribute(SKIP_ATTRIBUTE).orElse(null))) {
            return next.exchange(request);
        }

        long startTime = System.currentTimeMillis();
        String method = request.method().name();
        String url = request.url().toString();

        return next.exchange(request)
                .doOnSuccess(response -> recordCall(method, url, response.statusCode().value(), null, startTime))
                .doOnError(error -> recordCall(method, url, resolveErrorStatus(error), error, startTime));
    }

    private void recordCall(String method, String url, int httpStatus, Throwable error, long startTime) {
        long durationMs = System.currentTimeMillis() - startTime;
        boolean success = httpStatus >= 200 && httpStatus < 300;
        String errorMessage = success ? null : resolveErrorMessage(error);

        HttpCallEvent event = new HttpCallEvent(
                Instant.now(),
                HttpCallDirection.OUTBOUND,
                ExternalServiceNameResolver.resolve(url),
                method,
                method + " " + ExternalServiceNameResolver.sanitizeUrl(url),
                httpStatus,
                durationMs,
                success,
                errorMessage,
                null,
                RequestContext.getRequestId()
        );
        metricsCollector.record(event);
    }

    private static int resolveErrorStatus(Throwable error) {
        if (error instanceof WebClientResponseException responseException) {
            return responseException.getStatusCode().value();
        }
        return 0;
    }

    private static String resolveErrorMessage(Throwable error) {
        if (error == null) {
            return null;
        }
        return error.getMessage();
    }
}
