package caspco.ir.scf.service.api;

import caspco.ir.scf.config.ParsianProperties;
import caspco.ir.scf.dto.ApiResponse;
import caspco.ir.scf.monitor.ExternalServiceNameResolver;
import caspco.ir.scf.monitor.HttpCallDirection;
import caspco.ir.scf.monitor.HttpCallEvent;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import caspco.ir.scf.monitor.HttpMonitorWebClientFilter;
import caspco.ir.scf.util.LoggingUtil;
import caspco.ir.scf.util.RequestContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ReactiveHttpOutputMessage;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.RequestHeadersSpec;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.function.Function;


@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalApiCallService {

    private static final int MAX_ERROR_BODY_LENGTH = 2_000;

    private final WebClient webClient;
    private final WebClient thpWebClient; // Pre-configured for THP service
    private final ParsianProperties parsianProperties;
    private final ObjectMapper objectMapper;
    private final HttpCallMetricsCollector metricsCollector;

    // ==================== GET Methods ====================


    public Mono<ApiResponse> get(String url) {
        return exchangeWithMonitoring(webClient.get().uri(url), "GET", url)
                .doOnSubscribe(subscription -> log.info("External API GET request  URL: {}", url))
                .doOnSuccess(response -> log.info("External API GET response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API GET error  URL: {}  Error: {}", url, error.getMessage()))
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(throwable -> throwable instanceof WebClientResponseException
                                && ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                        .doBeforeRetry(retrySignal -> log.warn("Retrying external API GET call  Attempt: {}", retrySignal.totalRetries() + 1)));
    }


    public Mono<ApiResponse> getWithHeaders(String url, Map<String, String> headers) {
        var spec = webClient.get().uri(url);
        headers.forEach(spec::header);

        return exchangeWithMonitoring(spec, "GET", url)
                .doOnSubscribe(subscription -> log.info("External API GET with headers  URL: {}", url))
                .doOnSuccess(response -> log.info("External API GET response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API GET error  URL: {}  Error: {}", url, error.getMessage()));
    }

    // ==================== POST Methods ====================


    public <T> Mono<ApiResponse> post(String url, T requestBody) {
        return exchangeWithMonitoring(
                webClient.post().uri(url).contentType(MediaType.APPLICATION_JSON).bodyValue(requestBody),
                "POST",
                url)
                .doOnSubscribe(subscription -> log.info("External API POST request  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST error  URL: {}   Error: {}",
                        url, error.getMessage(), error))
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(throwable -> throwable instanceof WebClientResponseException
                                && ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                        .doBeforeRetry(retrySignal -> log.warn("Retrying external API POST call  Attempt: {}", retrySignal.totalRetries() + 1)));
    }


    public <T> Mono<ApiResponse> postJsonNoCustomHeaders(String url, T requestBody) {
        return postJsonNoCustomHeaders(url, requestBody, null);
    }


    public <T> Mono<ApiResponse> postJsonNoCustomHeaders(String url, T requestBody, Map<String, String> optionalHeaders) {
        var spec = webClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON);
        if (optionalHeaders != null) {
            optionalHeaders.forEach((k, v) -> {
                if (k != null && v != null && !v.isBlank()) {
                    spec.header(k, v);
                }
            });
        }
        return exchangeWithMonitoring(spec.bodyValue(requestBody), "POST", url)
                .doOnSubscribe(subscription -> log.info("External API POST JSON (no custom headers)  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST error  URL: {}  Error: {}",
                        url,  error.getMessage(), error));
    }

    public <T> ApiResponse postJsonNoCustomHeadersBlocking(String url, T requestBody) {
        return postJsonNoCustomHeadersBlocking(url, requestBody, null);
    }

    public <T> ApiResponse postJsonNoCustomHeadersBlocking(String url, T requestBody, Map<String, String> optionalHeaders) {
        return postJsonNoCustomHeaders(url, requestBody, optionalHeaders).block(Duration.ofSeconds(60));
    }


    public Mono<ApiResponse> postPlainTextNoCustomHeaders(String url, String body) {
        return postPlainTextNoCustomHeaders(url, body, null);
    }

    public Mono<ApiResponse> postPlainTextNoCustomHeaders(String url, String body, Map<String, String> optionalHeaders) {
        var spec = webClient.post()
                .uri(url)
                .contentType(MediaType.TEXT_PLAIN);
        if (optionalHeaders != null) {
            optionalHeaders.forEach((k, v) -> {
                if (k != null && v != null && !v.isBlank()) {
                    spec.header(k, v);
                }
            });
        }
        return exchangeWithMonitoring(spec.bodyValue(body), "POST", url)
                .doOnSubscribe(subscription -> log.info("External API POST text/plain  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST error  URL: {}   Error: {}",
                        url, error.getMessage(), error));
    }

    public Mono<ApiResponse> postUtf8BodyNoContentTypeHeader(String url, String body) {
        return postUtf8BodyNoContentTypeHeader(url, body, null);
    }

    public Mono<ApiResponse> postUtf8BodyNoContentTypeHeader(String url, String body, Map<String, String> optionalHeaders) {
        var spec = webClient.post().uri(url);
        if (optionalHeaders != null) {
            optionalHeaders.forEach((k, v) -> {
                if (k != null && v != null && !v.isBlank()) {
                    spec.header(k, v);
                }
            });
        }
        return exchangeWithMonitoring(spec.body(utf8BodyWithoutContentType(body)), "POST", url)
                .doOnSubscribe(subscription -> log.info("External API POST (no Content-Type)  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST error  URL: {}   Error: {}",
                        url,  error.getMessage(), error));
    }

    private static BodyInserter<Void, ReactiveHttpOutputMessage> utf8BodyWithoutContentType(String body) {
        return (outputMessage, context) -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            HttpHeaders headers = outputMessage.getHeaders();
            headers.remove(HttpHeaders.CONTENT_TYPE);
            headers.setContentLength(bytes.length);
            DataBuffer buffer = outputMessage.bufferFactory().wrap(bytes);
            return outputMessage.writeWith(Mono.just(buffer));
        };
    }

    public <T> Mono<ApiResponse> postWithHeaders(String url, T requestBody, Map<String, String> headers) {
        var spec = webClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON);

        headers.forEach(spec::header);

        return exchangeWithMonitoring(spec.bodyValue(requestBody), "POST", url)
                .doOnSubscribe(subscription -> log.info("External API POST with headers  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST error  URL: {}   Error: {}",
                        url, error.getMessage(), error));
    }


    public Mono<ApiResponse> postMultipartMetadataAndFile(
            String url,
            String metadataJson,
            byte[] fileBytes,
            String fileName,
            Map<String, String> headers) {
        HttpHeaders metadataPartHeaders = new HttpHeaders();
        metadataPartHeaders.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> metadataPart = new HttpEntity<>(metadataJson, metadataPartHeaders);

        HttpHeaders filePartHeaders = new HttpHeaders();
        filePartHeaders.setContentType(MediaType.APPLICATION_PDF);
        ByteArrayResource fileResource = new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() {
                return fileName != null && !fileName.isBlank() ? fileName : "document.pdf";
            }
        };
        HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(fileResource, filePartHeaders);

        MultiValueMap<String, HttpEntity<?>> multipart = new LinkedMultiValueMap<>();
        multipart.add("metadata", metadataPart);
        multipart.add("file", filePart);

        var spec = webClient.post().uri(url);
        if (headers != null) {
            headers.forEach((k, v) -> {
                if (k != null && v != null && !v.isBlank()
                        && !HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(k)) {
                    spec.header(k, v);
                }
            });
        }

        return exchangeWithMonitoring(
                spec.body(BodyInserters.fromMultipartData(multipart)),
                "POST",
                url,
                this::extractApiResponseForMultipartSign)
                .doOnSubscribe(subscription -> log.info("External API POST multipart (metadata+file)  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST multipart response  URL: {}  Status: {}", url,
                        response != null ? response.getHttpcode() : null))
                .doOnError(error -> log.error("External API POST multipart error  URL: {}   Error: {}", url,
                        error.getMessage(), error));
    }

    public ApiResponse postMultipartMetadataAndFileBlocking(
            String url,
            String metadataJson,
            byte[] fileBytes,
            String fileName,
            Map<String, String> headers,
            Duration timeout) {
        Duration t = timeout != null ? timeout : Duration.ofSeconds(120);
        return postMultipartMetadataAndFile(url, metadataJson, fileBytes, fileName, headers).block(t);
    }

    private Mono<ApiResponse> extractApiResponseForMultipartSign(ClientResponse response) {
        HttpStatusCode statusCode = response.statusCode();
        int code = statusCode.value();
        MediaType contentType = response.headers().contentType().orElse(null);
        boolean jsonLike = contentType != null && (MediaType.APPLICATION_JSON.includes(contentType)
                || contentType.toString().toLowerCase().contains("json"));
        if (jsonLike) {
            return response.bodyToMono(String.class)
                    .defaultIfEmpty("")
                    .map(body -> ApiResponse.builder()
                            .httpcode(code)
                            .body(body)
                            .build());
        }
        return response.bodyToMono(byte[].class)
                .defaultIfEmpty(new byte[0])
                .map(bytes -> ApiResponse.builder()
                        .httpcode(code)
                        .body(bytes.length > 0 ? Base64.getEncoder().encodeToString(bytes) : "")
                        .build());
    }

    // ==================== PUT Methods ====================


    public <T> Mono<ApiResponse> put(String url, T requestBody) {
        return exchangeWithMonitoring(
                webClient.put().uri(url).contentType(MediaType.APPLICATION_JSON).bodyValue(requestBody),
                "PUT",
                url)
                .doOnSubscribe(subscription -> log.info("External API PUT request  URL: {}", url))
                .doOnSuccess(response -> log.info("External API PUT response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API PUT error  URL: {}    Error: {}",
                        url, error.getMessage(), error));
    }

    // ==================== DELETE Methods ====================


    public Mono<ApiResponse> delete(String url) {
        return exchangeWithMonitoring(webClient.delete().uri(url), "DELETE", url)
                .doOnSubscribe(subscription -> log.info("External API DELETE request  URL: {}", url))
                .doOnSuccess(response -> log.info("External API DELETE response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API DELETE error  URL: {} Error: {}", url, error.getMessage()));
    }

    // ==================== THP Service Methods ====================


    public <T> Mono<ApiResponse> callThpService(String endpoint, T requestBody) {
        String thpUrl = resolveThpUrl(endpoint);
        return exchangeWithMonitoring(
                thpWebClient.post()
                        .uri(endpoint)
                        .header("X-Client-Id", parsianProperties.getClientid())
                        .header("X-Client-Secret", parsianProperties.getClientsecret())
                        .bodyValue(requestBody),
                "POST",
                thpUrl)
                .doOnSubscribe(subscription -> log.info("THP API call  Endpoint: {}", endpoint))
                .doOnSuccess(response -> log.info("THP API response  Endpoint: {}  Status: {}", endpoint, response.getHttpcode()))
                .doOnError(error -> {
                    log.error("THP API error  Endpoint: {}   Error: {}",
                            endpoint, error.getMessage(), error);
                    LoggingUtil.logException(this.getClass().getSimpleName(), "callThpService", 
                            error instanceof Exception ? (Exception) error : new RuntimeException(error.getMessage()), 
                            endpoint);
                })
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(2))
                        .filter(throwable -> throwable instanceof WebClientResponseException
                                && ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                        .doBeforeRetry(retrySignal -> log.warn("Retrying THP API call  Attempt: {}", retrySignal.totalRetries() + 1)));
    }

    // ==================== Form-UrlEncoded Methods (for OAuth2) ====================


    public Mono<ApiResponse> postFormUrlEncoded(String url, Map<String, String> formData) {
        // Convert Map to MultiValueMap for form data
        MultiValueMap<String, String> formValues = new LinkedMultiValueMap<>();
        formData.forEach(formValues::add);
        
        return exchangeWithMonitoring(
                webClient.post()
                        .uri(url)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(BodyInserters.fromFormData(formValues)),
                "POST",
                url)
                .doOnSubscribe(subscription -> log.info("External API POST form-urlencoded  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST form-urlencoded response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST form-urlencoded error  URL: {}   Error: {}",
                        url,  error.getMessage(), error))
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(throwable -> throwable instanceof WebClientResponseException
                                && ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                        .doBeforeRetry(retrySignal -> log.warn("Retrying external API POST form-urlencoded call Attempt: {}", retrySignal.totalRetries() + 1)));
    }


    public ApiResponse postFormUrlEncodedBlocking(String url, Map<String, String> formData) {
        return postFormUrlEncoded(url, formData).block(Duration.ofSeconds(30));
    }


    public Mono<ApiResponse> postFormUrlEncodedOptionalHeaders(String url, Map<String, String> formData,
            Map<String, String> optionalHeaders) {
        MultiValueMap<String, String> formValues = new LinkedMultiValueMap<>();
        if (formData != null) {
            formData.forEach(formValues::add);
        }
        var spec = webClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED);
        if (optionalHeaders != null) {
            optionalHeaders.forEach((k, v) -> {
                if (k != null && v != null && !v.isBlank()) {
                    spec.header(k, v);
                }
            });
        }
        return exchangeWithMonitoring(spec.body(BodyInserters.fromFormData(formValues)), "POST", url)
                .doOnSubscribe(subscription -> log.info("External API POST form-urlencoded  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST form-urlencoded response  URL: {}  Status: {}", url,
                        response.getHttpcode()))
                .doOnError(error -> log.error("External API POST form-urlencoded error  URL: {}    Error: {}", url,
                       error.getMessage(), error));
    }

    // ==================== POST with JSON String and OAuth2 Token ====================


    public Mono<ApiResponse> postWithJsonAndToken(String url, String jsonBody, String accessToken) {
        return exchangeWithMonitoring(
                webClient.post()
                        .uri(url)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(jsonBody),
                "POST",
                url)
                .doOnSubscribe(subscription -> log.info("External API POST with token  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST with token response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST with token error  URL: {}  Error: {}",
                        url, error.getMessage(), error))
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(throwable -> throwable instanceof WebClientResponseException
                                && ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                        .doBeforeRetry(retrySignal -> log.warn("Retrying external API POST with token call  Attempt: {}", retrySignal.totalRetries() + 1)));
    }


    public ApiResponse postWithJsonAndTokenBlocking(String url, String jsonBody, String accessToken) {
        return postWithJsonAndToken(url, jsonBody, accessToken).block(Duration.ofSeconds(30));
    }


    public <T> Mono<ApiResponse> postWithObjectAndToken(String url, T requestBody, String accessToken) {
        return exchangeWithMonitoring(
                webClient.post()
                        .uri(url)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(requestBody),
                "POST",
                url)
                .doOnSubscribe(subscription -> log.info("External API POST with token  URL: {}", url))
                .doOnSuccess(response -> log.info("External API POST with token response  URL: {}  Status: {}", url, response.getHttpcode()))
                .doOnError(error -> log.error("External API POST with token error  URL: {} Error: {}",
                        url, error.getMessage(), error))
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                        .filter(throwable -> throwable instanceof WebClientResponseException
                                && ((WebClientResponseException) throwable).getStatusCode().is5xxServerError())
                        .doBeforeRetry(retrySignal -> log.warn("Retrying external API POST with token call  Attempt: {}", retrySignal.totalRetries() + 1)));
    }


    public <T> ApiResponse postWithObjectAndTokenBlocking(String url, T requestBody, String accessToken) {
        return postWithObjectAndToken(url, requestBody, accessToken).block(Duration.ofSeconds(30));
    }

    // ==================== Helper Methods ====================


    private String serializeRequest(Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return String.valueOf(request);
        }
    }


    private Mono<ApiResponse> extractApiResponse(ClientResponse response) {
        HttpStatusCode statusCode = response.statusCode();
        
        return response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(body -> ApiResponse.builder()
                        .httpcode(statusCode.value())
                        .body(body)
                        .build());
    }


    public <T> T castToDto(ApiResponse apiResponse, Class<T> responseType) {
        if (apiResponse == null || apiResponse.getBody() == null || apiResponse.getBody().isEmpty()) {
            throw new RuntimeException("Cannot cast empty response body to " + responseType.getSimpleName());
        }

        try {
            return objectMapper.readValue(apiResponse.getBody(), responseType);
        } catch (Exception e) {
            log.error("Failed to cast response body to {} Body: {}  Error: {}",
                    responseType.getSimpleName(), apiResponse.getBody(), e.getMessage());
            throw new RuntimeException("Failed to parse response body to " + responseType.getSimpleName() + ": " + e.getMessage(), e);
        }
    }


    public <T> Mono<T> castToDto(Mono<ApiResponse> apiResponseMono, Class<T> responseType) {
        return apiResponseMono
                .map(apiResponse -> castToDto(apiResponse, responseType))
                .doOnError(error -> log.error("Failed to cast response to {}  Error: {}",
                        responseType.getSimpleName(), error.getMessage()));
    }

    private Mono<ApiResponse> exchangeWithMonitoring(RequestHeadersSpec<?> spec, String method, String url) {
        return exchangeWithMonitoring(spec, method, url, this::extractApiResponse);
    }

    private Mono<ApiResponse> exchangeWithMonitoring(
            RequestHeadersSpec<?> spec,
            String method,
            String url,
            Function<ClientResponse, Mono<ApiResponse>> responseExtractor
    ) {
        long startTime = System.currentTimeMillis();
        return spec.attribute(HttpMonitorWebClientFilter.SKIP_ATTRIBUTE, Boolean.TRUE)
                .exchangeToMono(response -> responseExtractor.apply(response)
                        .doOnSuccess(apiResponse -> recordOutboundCall(
                                method, url, apiResponse, System.currentTimeMillis() - startTime, null)))
                .doOnError(error -> recordOutboundCall(
                        method, url, null, System.currentTimeMillis() - startTime, error));
    }

    private void recordOutboundCall(
            String method,
            String url,
            ApiResponse apiResponse,
            long durationMs,
            Throwable error
    ) {
        int httpStatus = resolveHttpStatus(apiResponse, error);
        boolean success = httpStatus >= 200 && httpStatus < 300;

        ParsedOutboundError parsedError = ParsedOutboundError.empty();
        if (!success && apiResponse != null && apiResponse.getBody() != null && !apiResponse.getBody().isBlank()) {
            parsedError = parseOutboundError(apiResponse.getBody());
        }

        String errorMessage = null;
        Integer errorCode = null;
        if (!success) {
            errorMessage = parsedError.message();
            errorCode = parsedError.errorCode();
            if (errorMessage == null || errorMessage.isBlank()) {
                if (apiResponse != null && apiResponse.getBody() != null && !apiResponse.getBody().isBlank()) {
                    errorMessage = truncateErrorBody(LoggingUtil.maskSensitiveData(apiResponse.getBody()));
                } else if (error != null) {
                    errorMessage = error.getMessage();
                }
            }
        }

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
                errorCode,
                RequestContext.getRequestId()
        );
        metricsCollector.record(event);
    }

    private static int resolveHttpStatus(ApiResponse apiResponse, Throwable error) {
        if (apiResponse != null && apiResponse.getHttpcode() != null) {
            return apiResponse.getHttpcode();
        }
        if (error instanceof WebClientResponseException responseException) {
            return responseException.getStatusCode().value();
        }
        return 0;
    }

    private ParsedOutboundError parseOutboundError(String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            String message = null;
            if (root.has("message") && !root.get("message").isNull()) {
                message = root.get("message").asText();
            }

            Integer errorCode = null;
            if (root.has("errorCode") && !root.get("errorCode").isNull()) {
                errorCode = root.get("errorCode").asInt();
            }

            return new ParsedOutboundError(message, errorCode);
        } catch (Exception e) {
            return ParsedOutboundError.empty();
        }
    }

    private static String truncateErrorBody(String body) {
        if (body == null) {
            return null;
        }
        if (body.length() <= MAX_ERROR_BODY_LENGTH) {
            return body;
        }
        return body.substring(0, MAX_ERROR_BODY_LENGTH) + "...";
    }

    private String resolveThpUrl(String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            return endpoint;
        }
        if (endpoint.startsWith("http://") || endpoint.startsWith("https://")) {
            return endpoint;
        }
        String baseUrl = parsianProperties.getServiceurl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return endpoint;
        }
        if (baseUrl.endsWith("/") && endpoint.startsWith("/")) {
            return baseUrl + endpoint.substring(1);
        }
        if (!baseUrl.endsWith("/") && !endpoint.startsWith("/")) {
            return baseUrl + "/" + endpoint;
        }
        return baseUrl + endpoint;
    }

    private record ParsedOutboundError(String message, Integer errorCode) {
        private static ParsedOutboundError empty() {
            return new ParsedOutboundError(null, null);
        }
    }

    // ==================== Convenience Methods (Blocking) ====================


    public ApiResponse getBlocking(String url) {
        return get(url).block(Duration.ofSeconds(30));
    }


    public <T> ApiResponse postBlocking(String url, T requestBody) {
        return post(url, requestBody).block(Duration.ofSeconds(30));
    }


    public <T, R> R postBlocking(String url, T requestBody, Class<R> responseType) {
        ApiResponse apiResponse = post(url, requestBody).block(Duration.ofSeconds(30));
        return castToDto(apiResponse, responseType);
    }


    public <T, R> R callThpServiceBlocking(String endpoint, T requestBody, Class<R> responseType) {
        ApiResponse apiResponse = callThpService(endpoint, requestBody).block(Duration.ofSeconds(60));
        return castToDto(apiResponse, responseType);
    }
}
