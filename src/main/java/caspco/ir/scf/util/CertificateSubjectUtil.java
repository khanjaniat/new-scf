package caspco.ir.scf.util;

import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import javax.naming.InvalidNameException;
import javax.naming.ldap.LdapName;
import javax.naming.ldap.Rdn;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CertificateSubjectUtil {

    private static final String SERIAL_NUMBER_ATTR = "SERIALNUMBER";
    private static final String SERIAL_NUMBER_OID = "2.5.4.5";
    private static final Pattern SERIAL_NUMBER_DN_PATTERN = Pattern.compile(
            "(?:^|,)\\s*(?:SERIALNUMBER|OID\\.2\\.5\\.4\\.5)\\s*=\\s*([^,]+)",
            Pattern.CASE_INSENSITIVE);

    private CertificateSubjectUtil() {
    }

    /**
     * Decodes a base64 (optionally PEM) X.509 certificate and returns the Subject
     * SERIALNUMBER attribute (OID 2.5.4.5), typically the Iranian national code / national ID.
     */
    public static String extractSerialNumber(String certificate) {
        if (certificate == null || certificate.isBlank()) {
            throw new BaseException(
                    "گواهی امضا نامعتبر است",
                    ErrorCode.INVALID_REQUEST.getCode());
        }

        X509Certificate x509 = decodeCertificate(certificate);
        return extractSerialNumberFromSubject(x509);
    }

    private static X509Certificate decodeCertificate(String certificate) {
        try {
            String normalized = certificate
                    .replace("-----BEGIN CERTIFICATE-----", "")
                    .replace("-----END CERTIFICATE-----", "")
                    .replaceAll("\\s+", "");

            byte[] der = Base64.getDecoder().decode(normalized);
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            return (X509Certificate) factory.generateCertificate(new ByteArrayInputStream(der));
        } catch (IllegalArgumentException | CertificateException e) {
            throw new BaseException(
                    "گواهی امضا نامعتبر است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    e);
        }
    }

    private static String extractSerialNumberFromSubject(X509Certificate certificate) {
        String serial = findSerialNumberInDn(certificate.getSubjectX500Principal().toString());
        if (serial != null) {
            return serial;
        }

        serial = findSerialNumberInDn(certificate.getSubjectX500Principal().getName("RFC1779"));
        if (serial != null) {
            return serial;
        }

        serial = extractSerialNumberFromLdapName(certificate);
        if (serial != null) {
            return serial;
        }

        throw new BaseException(
                "کد ملی در گواهی امضا یافت نشد",
                ErrorCode.INVALID_REQUEST.getCode());
    }

    private static String findSerialNumberInDn(String dn) {
        if (dn == null || dn.isBlank()) {
            return null;
        }
        Matcher matcher = SERIAL_NUMBER_DN_PATTERN.matcher(dn);
        if (!matcher.find()) {
            return null;
        }
        String value = unquote(matcher.group(1).trim());
        return value.isEmpty() ? null : value;
    }

    private static String extractSerialNumberFromLdapName(X509Certificate certificate) {
        try {
            LdapName ldapName = new LdapName(certificate.getSubjectX500Principal().getName());
            for (Rdn rdn : ldapName.getRdns()) {
                String type = rdn.getType();
                if (SERIAL_NUMBER_ATTR.equalsIgnoreCase(type) || SERIAL_NUMBER_OID.equals(type)) {
                    String value = rdnValueAsString(rdn.getValue());
                    if (!value.isEmpty()) {
                        return value;
                    }
                }
            }
            return null;
        } catch (InvalidNameException e) {
            throw new BaseException(
                    "گواهی امضا نامعتبر است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    e);
        }
    }

    private static String rdnValueAsString(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof byte[] bytes) {
            return decodeAsn1DirectoryString(bytes);
        }
        return unquote(String.valueOf(value).trim());
    }

    /**
     * RFC 2253 encodes unknown/OID attributes as {@code #} + DER hex.
     * {@link Rdn#getValue()} then returns the DER bytes (tag + length + content),
     * not a printable string — {@code String.valueOf(byte[])} would be {@code [B@...}.
     */
    private static String decodeAsn1DirectoryString(byte[] der) {
        if (der.length == 0) {
            return "";
        }
        if (der.length >= 2) {
            int tag = der[0] & 0xFF;
            if (isDirectoryStringTag(tag)) {
                int index = 1;
                int length = der[1] & 0xFF;
                if ((length & 0x80) != 0) {
                    int numLenBytes = length & 0x7F;
                    index = 2;
                    length = 0;
                    for (int i = 0; i < numLenBytes && index < der.length; i++, index++) {
                        length = (length << 8) | (der[index] & 0xFF);
                    }
                } else {
                    index = 2;
                }
                if (length > 0 && index + length <= der.length) {
                    Charset charset = (tag == 0x1E)
                            ? StandardCharsets.UTF_16BE
                            : StandardCharsets.UTF_8;
                    return new String(der, index, length, charset).trim();
                }
            }
        }
        return new String(der, StandardCharsets.UTF_8).trim();
    }

    private static boolean isDirectoryStringTag(int tag) {
        return tag == 0x0C  // UTF8String
                || tag == 0x13  // PrintableString
                || tag == 0x14  // T61String / TeletexString
                || tag == 0x16  // IA5String
                || tag == 0x1A  // VisibleString
                || tag == 0x1E; // BMPString
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).trim();
        }
        return value;
    }
}
