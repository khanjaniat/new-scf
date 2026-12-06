package caspco.ir.scf.security;

import caspco.ir.scf.config.JwtProperties;
import caspco.ir.scf.service.JwtService;
import caspco.ir.scf.support.DualAuthTestTokens;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class TokenTypeDetectorTest {

    private TokenTypeDetector tokenTypeDetector;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        tokenTypeDetector = new TokenTypeDetector(new ObjectMapper());

        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setKey("test-secret-key-at-least-256-bits-long-for-hs256-signing-2026!!");
        jwtProperties.setTokenTime(3_600_000L);
        jwtProperties.setRefreshTokenTime(10_800_000L);
        jwtService = new JwtService(jwtProperties);
    }

    @Test
    void detect_internalHs256Token() {
        String token = DualAuthTestTokens.internalUser(jwtService);

        assertThat(tokenTypeDetector.detect(token)).isEqualTo(TokenType.INTERNAL);
    }

    @Test
    void detect_keycloakByRs256Header() {
        assertThat(tokenTypeDetector.detect(DualAuthTestTokens.KC_ADMIN)).isEqualTo(TokenType.KEYCLOAK);
    }

    @Test
    void detect_keycloakByIssuerClaim() {
        String header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"iss\":\"http://192.168.251.72:8080/realms/master\"}");
        String token = header + "." + payload + ".signature";

        assertThat(tokenTypeDetector.detect(token)).isEqualTo(TokenType.KEYCLOAK);
    }

    @Test
    void detect_malformedToken_defaultsToInternal() {
        assertThat(tokenTypeDetector.detect("not-a-jwt")).isEqualTo(TokenType.INTERNAL);
    }

    @Test
    void detect_realKeycloakAccessToken() {
        String token = "eyJhbGciOiJSUzI1NiIsInR5cCIgOiAiSldUIiwia2lkIiA6ICJfVlB0a1FjQkNBWTdfMldhdV93X1E2S0dFbHNmN3paX1JXRXJtZjFnTEo0In0.eyJleHAiOjE3ODEzNTI2MjAsImlhdCI6MTc4MTM1MDgyMCwianRpIjoiMzMxMDJiZGYtN2I0My00N2Y3LTkyODctYzFlZmQxY2M4YzhhIiwiaXNzIjoiaHR0cDovLzE5Mi4xNjguMjUxLjcyOjgwODAvcmVhbG1zL21hc3RlciIsInN1YiI6ImY6MjdjMWNiODktZDk1NC00YWQ4LWJhMjUtNjBlMmYyZDM2ODczOmFobWFkbmlhIiwidHlwIjoiQmVhcmVyIiwiYXpwIjoiU0NGIiwic2Vzc2lvbl9zdGF0ZSI6IjYzNGJjMDE3LWQzOWQtNDU2My04ODliLWE5ZDM0MzYzNDAyNSIsInNjb3BlIjoicHJvZmlsZSIsInNpZCI6IjYzNGJjMDE3LWQzOWQtNDU2My04ODliLWE5ZDM0MzYzNDAyNSIsImJyYW5jaENvZGUiOiIxMDAxIiwibG90dXNSb2xlcyI6WyIxIl0sIm5hbWUiOiLYp9mF24wg2KfYrdmFIiwiYnJhbmNoTmFtZSI6Itio2YTZiNin2LEg2qnYtNin2YjYsdiyIiwicHJlZmVycmVkX3VzZXJuYW1lIjoiYWhtYWRuaWEiLCJwb3NpdGlvbiI6Itix2KbbjNizINi02LnYqNmHINmF2YXYqtin2LIifQ.KO_2JYD76rR9_zh7XrP08mLPx5xA0TLnEZmIPnKImID5kHxUnUb8rVgc3DpHsZKNEraC1llQZ6X6EaOK8lCsAXrqmXtDSN2Qq5iT3vaM3TX5H4qvpN_W8C73TtTn8pYKSgeH-cEY1wP2qiK2pDoRq6wWp_6HbiEaoTH3F1I5bi1T4fXG7fnd6xNbJPft1Ex-dBH-wNgq-_AvycbHEStz4apDVHbTamOrZCkeL6s_GlA7ll2GJ8aLSR5N3rI_SkiRbhJN-xrsLP0oYOtaNTTo_VlGIjbc09ks6xtScbMEBQRb5omZPQHL9BdFPQD5WeHeJt2qwKU8AUqfScggUfyvgg";
        assertThat(tokenTypeDetector.detect(token)).isEqualTo(TokenType.KEYCLOAK);
        assertThat(tokenTypeDetector.isKeycloakShaped(token)).isTrue();
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
