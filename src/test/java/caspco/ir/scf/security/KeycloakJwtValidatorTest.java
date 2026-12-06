package caspco.ir.scf.security;

import caspco.ir.scf.config.KeycloakProperties;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakJwtValidatorTest {

    @Test
    void resolveJwkSetUri_usesConfiguredValue() throws Exception {
        KeycloakProperties properties = new KeycloakProperties();
        properties.setIssuerUri("http://192.168.251.72:8080/realms/master");
        properties.setJwkSetUri("http://192.168.251.72:8080/realms/master/protocol/openid-connect/certs");
        properties.setClientId("SCF");

        KeycloakJwtValidator validator = new KeycloakJwtValidator(properties, new HttpCallMetricsCollector());

        assertThat(invokeResolveJwkSetUri(validator))
                .isEqualTo("http://192.168.251.72:8080/realms/master/protocol/openid-connect/certs");
    }

    @Test
    void resolveJwkSetUri_fallsBackToIssuerCertsPath() throws Exception {
        KeycloakProperties properties = new KeycloakProperties();
        properties.setIssuerUri("http://192.168.251.72:8080/realms/master/");
        properties.setClientId("SCF");

        KeycloakJwtValidator validator = new KeycloakJwtValidator(properties, new HttpCallMetricsCollector());

        assertThat(invokeResolveJwkSetUri(validator))
                .isEqualTo("http://192.168.251.72:8080/realms/master/protocol/openid-connect/certs");
    }

    private static String invokeResolveJwkSetUri(KeycloakJwtValidator validator) throws Exception {
        Method method = KeycloakJwtValidator.class.getDeclaredMethod("resolveJwkSetUri");
        method.setAccessible(true);
        return (String) method.invoke(validator);
    }
}
