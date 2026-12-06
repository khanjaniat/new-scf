package caspco.ir.scf.util;

import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;


@Slf4j
public class SecurityUtil {


    public static String calculateDigest(String requestBody) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(requestBody.getBytes(StandardCharsets.UTF_8));
            String base64Hash = Base64.getEncoder().encodeToString(hash);
            return "SHA-256=" + base64Hash;
        } catch (NoSuchAlgorithmException e) {
            log.error("Failed to calculate SHA-256 digest: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to calculate digest", e);
        }
    }


    public static String calculateSignature(String requestBody, String method, String path, 
                                           String digest, String privateKey) {
        // TODO: Implement actual signature algorithm based on Barat API documentation
        // This is a placeholder implementation
        log.warn("Signature calculation not fully implemented - using placeholder");
        
        // Example: Create signature string from components
        // String signatureString = method + "\n" + path + "\n" + digest + "\n" + requestBody;
        
        // If private key is provided, use it for signing
        if (privateKey != null && !privateKey.isEmpty()) {
            // TODO: Implement RSA or HMAC signing based on Barat API requirements
            // For now, return placeholder
            return "{sign}";
        }
        
        // Placeholder signature
        return "{sign}";
    }


    public static String calculateRSASignature(String data, String privateKeyPEM) {
        // TODO: Implement RSA signature if required by Barat API

        log.warn("RSA signature calculation not implemented");
        return "{sign}";
    }
}

