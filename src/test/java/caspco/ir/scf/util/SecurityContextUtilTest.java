package caspco.ir.scf.util;

import caspco.ir.scf.config.JwtProperties;
import caspco.ir.scf.security.TokenPrincipal;
import caspco.ir.scf.security.TokenPrincipalHolder;
import caspco.ir.scf.security.TokenType;
import caspco.ir.scf.security.TokenTypeDetector;
import caspco.ir.scf.service.JwtService;
import caspco.ir.scf.support.DualAuthTestTokens;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityContextUtilTest {

    private SecurityContextUtil securityContextUtil;
    private JwtService jwtService;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();

        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setKey("test-secret-key-at-least-256-bits-long-for-hs256-signing-2026!!");
        jwtProperties.setTokenTime(3_600_000L);
        jwtProperties.setRefreshTokenTime(10_800_000L);
        jwtService = new JwtService(jwtProperties);
        securityContextUtil = new SecurityContextUtil(
                jwtService,
                new TokenTypeDetector(new ObjectMapper())
        );

        request = new MockHttpServletRequest();
    }

    @Test
    void readsClaimsFromTokenPrincipal() {
        TokenPrincipal principal = new TokenPrincipal(
                TokenType.KEYCLOAK,
                "ahmadnia",
                "ADMIN",
                1L,
                1L,
                42L,
                "1001",
                null,
                null,
                null
        );
        TokenPrincipalHolder.set(request, principal);

        assertThat(securityContextUtil.getCurrentUsername(request)).isEqualTo("ahmadnia");
        assertThat(securityContextUtil.getCurrentUserId(request)).isEqualTo(1L);
        assertThat(securityContextUtil.getCurrentCompanyId(request)).isEqualTo(1L);
        assertThat(securityContextUtil.getCurrentUserRole(request)).isEqualTo("ADMIN");
        assertThat(securityContextUtil.getCurrentBranchId(request)).isEqualTo(42L);
    }

    @Test
    void fallsBackToInternalJwtWhenPrincipalMissing() {
        String token = DualAuthTestTokens.internalUser(jwtService);
        request.addHeader("Authorization", "Bearer " + token);

        assertThat(securityContextUtil.getCurrentUsername(request)).isEqualTo("user1");
        assertThat(securityContextUtil.getCurrentUserId(request)).isEqualTo(10L);
        assertThat(securityContextUtil.getCurrentCompanyId(request)).isEqualTo(20L);
        assertThat(securityContextUtil.getCurrentUserRole(request)).isEqualTo("USER");
    }

    @Test
    void doesNotParseKeycloakTokenWithInternalJwtService() {
        TokenPrincipal principal = new TokenPrincipal(
                TokenType.KEYCLOAK,
                "ahmadnia",
                "ADMIN",
                null,
                null,
                null,
                "1001",
                null,
                null,
                null
        );
        TokenPrincipalHolder.set(request, principal);
        request.addHeader("Authorization", "Bearer " + DualAuthTestTokens.KC_ADMIN);

        assertThat(securityContextUtil.getCurrentUserId(request)).isNull();
        assertThat(securityContextUtil.getCurrentUsername(request)).isEqualTo("ahmadnia");
    }

    @Test
    void hasValidAdminContext_acceptsKeycloakAdminWithoutUserId() {
        TokenPrincipal principal = new TokenPrincipal(
                TokenType.KEYCLOAK,
                "ahmadnia",
                "ADMIN",
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        TokenPrincipalHolder.set(request, principal);

        assertThat(securityContextUtil.hasValidAdminContext(request)).isTrue();
        assertThat(securityContextUtil.getCurrentUserId(request)).isNull();
    }

    @Test
    void hasValidBranchContext_acceptsKeycloakBranchWithBranchId() {
        TokenPrincipal principal = new TokenPrincipal(
                TokenType.KEYCLOAK,
                "branchuser",
                "BRANCH",
                null,
                null,
                42L,
                "1001",
                "مهر شاه",
                "بلوار کشاورز",
                "معاون مدیرعامل"
        );
        TokenPrincipalHolder.set(request, principal);

        assertThat(securityContextUtil.getCurrentDisplayName(request)).isEqualTo("مهر شاه");
        assertThat(securityContextUtil.getCurrentBranchName(request)).isEqualTo("بلوار کشاورز");
        assertThat(securityContextUtil.getCurrentPosition(request)).isEqualTo("معاون مدیرعامل");
        assertThat(securityContextUtil.getCurrentUsername(request)).isEqualTo("branchuser");
        assertThat(securityContextUtil.hasValidBranchContext(request)).isTrue();
        assertThat(securityContextUtil.hasValidStaffContext(request)).isTrue();
    }

    @Test
    void hasValidBranchContext_acceptsInternalBranchWithCompanyId() {
        String token = DualAuthTestTokens.internalBranch(jwtService);
        request.addHeader("Authorization", "Bearer " + token);

        assertThat(securityContextUtil.hasValidBranchContext(request)).isTrue();
    }

    @AfterEach
    void cleanup() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }
}
