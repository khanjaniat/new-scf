package caspco.ir.scf.security;

import caspco.ir.scf.config.KeycloakProperties;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import caspco.ir.scf.util.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Validates Keycloak-issued JWTs for SCF staff (ADMIN/BRANCH) and optional USER SSO.
 *
 * <h2>Required JWT claims (SSO contract)</h2>
 * <ul>
 *   <li>{@code preferred_username} — audit identity for all roles (required)</li>
 *   <li>{@code lotusRoles} — SCF role id ({@code 1=ADMIN}, {@code 2=BRANCH}, {@code 3=USER}, …); mapped via {@link caspco.ir.scf.util.Role}</li>
 *   <li>{@code azp} — authorized party; must match configured {@code keycloak.client-id} (typically {@code SCF})</li>
 *   <li>{@code branchCode} — required for {@code BRANCH}; resolved against {@code PROVIDER_BRANCH} for {@code branchId} and optional {@code companyId}</li>
 * </ul>
 *
 * <p>Claims intentionally <em>not</em> required in Keycloak JWT: {@code userId}, {@code companyId}.
 * For ADMIN/BRANCH, {@link caspco.ir.scf.filter.JwtAuthenticationFilter} enriches {@code companyId}
 * from the branch record or defaults to {@code 1}.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakJwtValidator {

    private final KeycloakProperties keycloakProperties;
    private final HttpCallMetricsCollector metricsCollector;

    private volatile JwtDecoder jwtDecoder;

    public KeycloakValidationResult validate(String token) {
        if (token == null || token.isBlank()) {
            return KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN);
        }

        try {
            Jwt jwt = getDecoder().decode(token);

            String azp = jwt.getClaimAsString("azp");
            if (!keycloakProperties.getClientId().equals(azp)) {
                log.error("Keycloak token rejected: azp '{}' does not match client '{}'",
                        azp, keycloakProperties.getClientId());
                return KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN);
            }

            String username = jwt.getClaimAsString("preferred_username");
            if (username == null || username.isBlank()) {
                String sub = jwt.getSubject();
                if (sub != null) {
                    int lastColon = sub.lastIndexOf(':');
                    username = lastColon >= 0 ? sub.substring(lastColon + 1) : sub;
                }
            }
            if (username == null || username.isBlank()) {
                log.warn("Keycloak token rejected: missing preferred_username and sub");
                return KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN);
            }

            String role = resolveRole(jwt);
            if (role == null) {
                log.warn("Keycloak token rejected: missing or unknown lotusRoles for username='{}'", username);
                return KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.UNKNOWN_ROLE);
            }

            log.info("Keycloak token validated for username='{}' role='{}' iss='{}'",
                    username, role, jwt.getIssuer());

            return KeycloakValidationResult.success(new KeycloakTokenClaims(
                    username,
                    role,
                    toLong(jwt.getClaim("userId")),
                    toLong(jwt.getClaim("companyId")),
                    toStringClaim(jwt.getClaim("branchCode")),
                    jwt.getClaimAsString("name"),
                    jwt.getClaimAsString("branchName"),
                    jwt.getClaimAsString("position")
            ));
        } catch (JwtException e) {
            log.error("Keycloak token validation failed: {}", e.getMessage());
            return KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN);
        } catch (Exception e) {
            log.error("Keycloak JWT decoder error: {}", e.getMessage());
            return KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN);
        }
    }

    private JwtDecoder getDecoder() {
        JwtDecoder existing = jwtDecoder;
        if (existing != null) {
            return existing;
        }
        synchronized (this) {
            if (jwtDecoder != null) {
                return jwtDecoder;
            }

            String jwkSetUri = resolveJwkSetUri();
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
                    .restOperations(keycloakRestTemplate())
                    .build();
            OAuth2TokenValidator<Jwt> issuerValidator =
                    JwtValidators.createDefaultWithIssuer(keycloakProperties.getIssuerUri());
            decoder.setJwtValidator(issuerValidator);
            jwtDecoder = decoder;
            log.info("Keycloak JWT decoder initialized (jwk-set-uri: {})", jwkSetUri);
            return jwtDecoder;
        }
    }

    private RestTemplate keycloakRestTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.setRequestFactory(new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()));
        restTemplate.getInterceptors().add(new KeycloakHttpLoggingInterceptor(metricsCollector));
        return restTemplate;
    }

    private String resolveJwkSetUri() {
        if (keycloakProperties.getJwkSetUri() != null && !keycloakProperties.getJwkSetUri().isBlank()) {
            return keycloakProperties.getJwkSetUri().trim();
        }
        String issuer = keycloakProperties.getIssuerUri();
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalStateException("keycloak.issuer-uri or keycloak.jwk-set-uri must be configured");
        }
        return issuer.replaceAll("/$", "") + "/protocol/openid-connect/certs";
    }

    private String resolveRole(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null) {
            Object scfEntry = resourceAccess.get(keycloakProperties.getClientId());
            if (scfEntry instanceof Map<?, ?> scfMap) {
                Object rolesObj = scfMap.get("roles");
                if (rolesObj instanceof List<?> roles) {
                    for (Object r : roles) {
                        Role mapped = Role.fromKeycloakRoleName(String.valueOf(r));
                        if (mapped != null) {
                            return mapped.getValue();
                        }
                    }
                }
            }
        }
        return null;
    }

    private static Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static String toStringClaim(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }
}
