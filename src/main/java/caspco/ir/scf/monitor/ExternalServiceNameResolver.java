package caspco.ir.scf.monitor;

import java.net.URI;
import java.util.Locale;

public final class ExternalServiceNameResolver {

    private ExternalServiceNameResolver() {
    }

    public static String resolve(String url) {
        if (url == null || url.isBlank()) {
            return "External";
        }

        String lower = url.toLowerCase(Locale.ROOT);

        if (containsAny(lower, "keycloak", "/realms/", "openid-connect")) {
            return "Keycloak";
        }
        if (containsAny(lower, "digisign.parsian-bank", "digitalsignature")) {
            return "DigitalSignature";
        }
        if (containsAny(lower, "shaparak", "pec.shaparak")) {
            return "IEC";
        }
        if (containsAny(lower, "barat")) {
            return "Barat";
        }
        if (containsAny(lower, "parsian-bank", "oauth2.parsian", "openapi.parsian")) {
            return "Parsian";
        }
        if (containsAny(lower, "dss")) {
            return "DSS";
        }
        if (containsAny(lower, "eghtesadodarai", "eghtesad")) {
            return "Eghtesadodarai";
        }

        return "External";
    }

    public static String sanitizeUrl(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }

        try {
            URI uri = URI.create(url);
            if (uri.getScheme() == null) {
                return stripQuery(url);
            }
            StringBuilder sanitized = new StringBuilder();
            sanitized.append(uri.getScheme()).append("://").append(uri.getHost());
            if (uri.getPort() > 0) {
                sanitized.append(':').append(uri.getPort());
            }
            if (uri.getPath() != null) {
                sanitized.append(uri.getPath());
            }
            return sanitized.toString();
        } catch (Exception e) {
            return stripQuery(url);
        }
    }

    private static String stripQuery(String url) {
        int queryIndex = url.indexOf('?');
        return queryIndex >= 0 ? url.substring(0, queryIndex) : url;
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
