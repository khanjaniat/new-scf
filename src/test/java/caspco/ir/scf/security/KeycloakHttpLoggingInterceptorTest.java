package caspco.ir.scf.security;

import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KeycloakHttpLoggingInterceptorTest {

    private KeycloakHttpLoggingInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new KeycloakHttpLoggingInterceptor(new HttpCallMetricsCollector());
    }

    @Test
    void logsSuccessfulKeycloakResponse() throws Exception {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://localhost/certs"));
        MockClientHttpResponse response = new MockClientHttpResponse(
                "{\"keys\":[{\"kid\":\"abc\"}]}".getBytes(),
                HttpStatus.OK
        );
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json");

        ClientHttpRequestExecution execution = (req, body) -> response;

        ClientHttpResponse actual = interceptor.intercept(request, new byte[0], execution);

        assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void propagatesIOException() {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://localhost/certs"));

        ClientHttpRequestExecution execution = (req, body) -> {
            throw new java.io.IOException("connection reset");
        };

        assertThatThrownBy(() -> interceptor.intercept(request, new byte[0], execution))
                .isInstanceOf(java.io.IOException.class)
                .hasMessage("connection reset");
    }
}
