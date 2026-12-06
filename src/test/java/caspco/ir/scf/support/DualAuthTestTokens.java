package caspco.ir.scf.support;

import caspco.ir.scf.service.JwtService;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class DualAuthTestTokens {

    public static final String KC_ADMIN = fakeRs256Token("kc-admin");
    public static final String KC_BRANCH = fakeRs256Token("kc-branch");
    public static final String KC_INVALID = fakeRs256Token("kc-invalid");
    public static final String KC_WRONG_AZP = fakeRs256Token("kc-wrong-azp");

    private DualAuthTestTokens() {
    }

    public static String internalUser(JwtService jwtService) {
        return jwtService.generateAccessToken("user1", 10L, 20L, "USER", null);
    }

    public static String internalAdmin(JwtService jwtService) {
        return jwtService.generateAccessToken("admin1", 1L, 1L, "ADMIN", null);
    }

    public static String internalBranch(JwtService jwtService) {
        return jwtService.generateAccessToken("branch1", 1L, 1L, "BRANCH", 99L);
    }

    static String fakeRs256Token(String marker) {
        String header = base64Url("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"iss\":\"http://localhost:8080/realms/master\",\"marker\":\"" + marker + "\"}");
        return header + "." + payload + ".fake-signature";
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
