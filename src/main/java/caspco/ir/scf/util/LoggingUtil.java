package caspco.ir.scf.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Slf4j
public class LoggingUtil {

    private static final Set<String> SENSITIVE_FIELDS = new HashSet<>(Arrays.asList(
            "password", "passwordHash", "password_hash", "pwd", "pass",
            "secret", "token", "accessToken", "refreshToken", "authorization",
            "otp", "otpCode", "otp_code", "pin", "ssn", "creditCard", "cvv",
            "pdfSignBase64Doc", "invoiceDocBase64", "imageBase64", "invoiceFileBase64",
            "accountWithdrawalPermitBase64", "unSignedPdf", "pdfData","signedPdf"
    ));

    private static final String MASKED_VALUE = "***MASKED***";
    private static final ObjectMapper objectMapper = new ObjectMapper();


    public static String maskSensitiveData(String json) {
        if (json == null || json.isEmpty()) {
            return json;
        }

        try {
            JsonNode root = objectMapper.readTree(json);
            if (root instanceof ObjectNode objectNode) {
                maskSensitiveFields(objectNode);
            } else if (root instanceof ArrayNode arrayNode) {
                maskSensitiveFieldsInArray(arrayNode);
            }
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            // If JSON parsing fails, try simple string replacement
            return maskSensitiveDataSimple(json);
        }
    }

    private static boolean isSensitiveFieldName(String fieldName) {
        String lowerFieldName = fieldName.toLowerCase(Locale.ROOT);
        return SENSITIVE_FIELDS.stream()
                .anyMatch(f -> lowerFieldName.contains(f.toLowerCase(Locale.ROOT)));
    }

    private static void maskSensitiveFields(ObjectNode node) {
        node.fieldNames().forEachRemaining(fieldName -> {
            JsonNode child = node.get(fieldName);
            if (isSensitiveFieldName(fieldName)) {
                node.put(fieldName, MASKED_VALUE);
            } else if (child.isObject()) {
                maskSensitiveFields((ObjectNode) child);
            } else if (child.isArray()) {
                maskSensitiveFieldsInArray((ArrayNode) child);
            }
        });
    }

    private static void maskSensitiveFieldsInArray(ArrayNode array) {
        for (JsonNode el : array) {
            if (el.isObject()) {
                maskSensitiveFields((ObjectNode) el);
            } else if (el.isArray()) {
                maskSensitiveFieldsInArray((ArrayNode) el);
            }
        }
    }


    private static String maskSensitiveDataSimple(String data) {
        String result = data;
        for (String field : SENSITIVE_FIELDS) {
            // Pattern: "fieldName":"value" or "fieldName": "value"
            result = result.replaceAll(
                    "(?i)(\"" + field + "\"\\s*:\\s*\")([^\"]+)(\")",
                    "$1" + MASKED_VALUE + "$3"
            );
        }
        return result;
    }


    public static String maskSensitiveData(Object obj) {
        if (obj == null) {
            return "null";
        }
        try {
            String json = objectMapper.writeValueAsString(obj);
            return maskSensitiveData(json);
        } catch (Exception e) {
            return obj.toString();
        }
    }


    public static void logException(String className, String methodName, Exception ex, Object... args) {
        String requestId = MDC.get("requestId") != null ? MDC.get("requestId") : "N/A";
        StringBuilder logMessage = new StringBuilder();
        logMessage.append(String.format("Exception in %s.%s ", className, methodName));

        if (args != null && args.length > 0) {
            logMessage.append("  Input: ");
            for (int i = 0; i < args.length; i++) {
                if (args[i] != null) {
                    String argStr = maskSensitiveData(args[i].toString());
                    logMessage.append(String.format("arg[%d]=%s ", i, argStr));
                }
            }
        }

        logMessage.append(String.format("  Error: %s", ex.getMessage()));

        log.error(logMessage.toString(), ex);
    }
}

