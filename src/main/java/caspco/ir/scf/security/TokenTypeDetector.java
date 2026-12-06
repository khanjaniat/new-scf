package caspco.ir.scf.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

@Component
public class TokenTypeDetector {

    private static final String REALMS_PATH = "/realms/";

    private final ObjectMapper objectMapper;

    public TokenTypeDetector(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public TokenType detect(String token) {
        if (isKeycloakShaped(token)) {
            return TokenType.KEYCLOAK;
        }
        return TokenType.INTERNAL;
    }

    public boolean isKeycloakShaped(String token) {
        if (token == null) {
            return false;
        }

        String normalized = token.trim();
        if (normalized.isEmpty()) {
            return false;
        }

        String[] parts = normalized.split("\\.");
        if (parts.length < 2) {
            return false;
        }

        try {
            JsonNode header = decodeJwtPart(parts[0]);
            if (header != null) {
                String alg = textValue(header.get("alg"));
                if (isAsymmetricAlg(alg)) {
                    return true;
                }
                if (header.hasNonNull("kid")) {
                    return true;
                }
            }

            JsonNode payload = decodeJwtPart(parts[1]);
            if (payload != null) {
                String iss = textValue(payload.get("iss"));
                if (iss != null && iss.contains(REALMS_PATH)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
            // Malformed token — let the internal validator reject it.
        }

        return false;
    }

    private JsonNode decodeJwtPart(String encodedPart) throws Exception {
        byte[] decoded = Base64.getUrlDecoder().decode(encodedPart);
        return objectMapper.readTree(new String(decoded, StandardCharsets.UTF_8));
    }

    private static boolean isAsymmetricAlg(String alg) {
        if (alg == null || alg.isBlank()) {
            return false;
        }
        String normalized = alg.trim().toUpperCase(Locale.ROOT);
        return normalized.startsWith("RS")
                || normalized.startsWith("ES")
                || normalized.startsWith("PS");
    }

    private static String textValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText(null);
        return (value == null || value.isBlank()) ? null : value;
    }
}
