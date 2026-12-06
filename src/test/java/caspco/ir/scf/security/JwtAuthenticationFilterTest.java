package caspco.ir.scf.security;

import caspco.ir.scf.config.JwtProperties;
import caspco.ir.scf.config.SecurityAuthResponseWriter;
import caspco.ir.scf.filter.JwtAuthenticationFilter;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.security.KeycloakValidationResult;
import caspco.ir.scf.service.JwtService;
import caspco.ir.scf.support.DualAuthTestTokens;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private KeycloakJwtValidator keycloakJwtValidator;

    @Mock
    private BranchContextResolver branchContextResolver;

    @Mock
    private TokenTypeDetector tokenTypeDetector;

    @Mock
    private FilterChain filterChain;

    @Mock
    private SecurityAuthResponseWriter authResponseWriter;

    private JwtService jwtService;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setKey("test-secret-key-at-least-256-bits-long-for-hs256-signing-2026!!");
        jwtProperties.setTokenTime(3_600_000L);
        jwtProperties.setRefreshTokenTime(10_800_000L);
        jwtService = new JwtService(jwtProperties);

        filter = new JwtAuthenticationFilter(
                jwtService,
                tokenTypeDetector,
                keycloakJwtValidator,
                branchContextResolver,
                authResponseWriter
        );
    }

    @Test
    void internalPathFallback_retriesKeycloakForRs256Token() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_ADMIN)).thenReturn(TokenType.INTERNAL);
        when(tokenTypeDetector.isKeycloakShaped(DualAuthTestTokens.KC_ADMIN)).thenReturn(true);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_ADMIN))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("ahmadnia", "ADMIN", 1L, 1L, null, null, null, null)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_ADMIN);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        assertThat(TokenPrincipalHolder.get(request).source()).isEqualTo(TokenType.KEYCLOAK);
    }

    @Test
    void internalUserToken_setsRoleUserAndPrincipal() throws Exception {
        String token = DualAuthTestTokens.internalUser(jwtService);
        when(tokenTypeDetector.detect(token)).thenReturn(TokenType.INTERNAL);
        MockHttpServletRequest request = bearerRequest(token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.source()).isEqualTo(TokenType.INTERNAL);
        assertThat(principal.username()).isEqualTo("user1");
        assertThat(principal.userId()).isEqualTo(10L);
        assertThat(principal.companyId()).isEqualTo(20L);
        assertThat(principal.role()).isEqualTo("USER");
    }

    @Test
    void transition_internalBranchToken_setsRoleBranch() throws Exception {
        String token = DualAuthTestTokens.internalBranch(jwtService);
        when(tokenTypeDetector.detect(token)).thenReturn(TokenType.INTERNAL);
        MockHttpServletRequest request = bearerRequest(token);

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_BRANCH");

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.source()).isEqualTo(TokenType.INTERNAL);
        assertThat(principal.role()).isEqualTo("BRANCH");
        assertThat(principal.branchId()).isEqualTo(99L);
    }

    @Test
    void keycloakAdminToken_setsRoleAdminAndClaims() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_ADMIN)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_ADMIN))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("ahmadnia", "ADMIN", 1L, 1L, null, null, null, null)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_ADMIN);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.source()).isEqualTo(TokenType.KEYCLOAK);
        assertThat(principal.username()).isEqualTo("ahmadnia");
        assertThat(principal.userId()).isEqualTo(1L);
        assertThat(principal.companyId()).isEqualTo(1L);
        assertThat(principal.role()).isEqualTo("ADMIN");
    }

    @Test
    void keycloakAdminToken_withoutDbUser_authenticatesWithNullUserId() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_ADMIN)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_ADMIN))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("ahmadnia", "ADMIN", null, null, null, null, null, null)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_ADMIN);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.userId()).isNull();
        assertThat(principal.companyId()).isEqualTo(1L);
        assertThat(principal.username()).isEqualTo("ahmadnia");
    }

    @Test
    void keycloakBranchToken_enrichesCompanyIdFromBranchContext() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_BRANCH)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", null, null, "1001", null, null, null)));
        when(branchContextResolver.resolve("1001")).thenReturn(Optional.of(new BranchContext(42L, 5L)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_BRANCH);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.branchId()).isEqualTo(42L);
        assertThat(principal.companyId()).isEqualTo(5L);
    }

    @Test
    void keycloakBranchToken_fallbackCompanyIdWhenBranchHasNoCompany() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_BRANCH)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", null, null, "1001", null, null, null)));
        when(branchContextResolver.resolve("1001")).thenReturn(Optional.of(new BranchContext(42L, null)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_BRANCH);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.branchId()).isEqualTo(42L);
        assertThat(principal.companyId()).isEqualTo(1L);
    }

    @Test
    void keycloakBranchToken_prefersJwtCompanyIdOverBranchContext() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_BRANCH)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", null, 99L, "1001", null, null, null)));
        when(branchContextResolver.resolve("1001")).thenReturn(Optional.of(new BranchContext(42L, 5L)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_BRANCH);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.companyId()).isEqualTo(99L);
    }

    @Test
    void keycloakBranchToken_rejectsWhenBranchNotFound() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_BRANCH)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", null, null, "1001", null, null, null)));
        when(branchContextResolver.resolve("1001")).thenReturn(Optional.empty());

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_BRANCH);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(TokenPrincipalHolder.get(request)).isNull();
        verify(authResponseWriter).writeBadRequest(
                eq(response),
                eq(ErrorCode.INVALID_BRANCH_TOKEN),
                eq(true),
                eq("شعبه 1001 معتبر نمی باشد و در سامانه وجود ندارد")
        );
        verifyNoInteractions(filterChain);
    }

    @Test
    void keycloakBranchToken_rejectsWhenBranchCodeMissing_usesFallbackMessage() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_BRANCH)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", null, null, null, null, null, null)));
        when(branchContextResolver.resolve(null)).thenReturn(Optional.empty());

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_BRANCH);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(authResponseWriter).writeBadRequest(
                eq(response),
                eq(ErrorCode.INVALID_BRANCH_TOKEN),
                eq(true),
                eq(ErrorCode.INVALID_BRANCH_TOKEN.getMessage())
        );
        verifyNoInteractions(filterChain);
    }

    @Test
    void keycloakBranchToken_resolvesBranchIdFromBranchCode() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_BRANCH)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", 1L, 1L, "1001", null, null, null)));
        when(branchContextResolver.resolve("1001")).thenReturn(Optional.of(new BranchContext(42L, null)));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_BRANCH);
        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_BRANCH");

        TokenPrincipal principal = TokenPrincipalHolder.get(request);
        assertThat(principal.branchCode()).isEqualTo("1001");
        assertThat(principal.branchId()).isEqualTo(42L);
        assertThat(principal.companyId()).isEqualTo(1L);
    }

    @Test
    void invalidKeycloakToken_doesNotAuthenticate() throws Exception {
        when(tokenTypeDetector.detect(DualAuthTestTokens.KC_INVALID)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_INVALID))
                .thenReturn(KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN));

        MockHttpServletRequest request = bearerRequest(DualAuthTestTokens.KC_INVALID);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(TokenPrincipalHolder.get(request)).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void monitoringPath_skipsJwtProcessing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/monitoring/summary");
        request.addHeader("Authorization", "Bearer fake-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(tokenTypeDetector, keycloakJwtValidator);
    }

    @Test
    void keycloakUnknownRole_returnsInvalidRoleTokenAndForceLogout() throws Exception {
        String token = "kc-unknown-role-token";
        when(tokenTypeDetector.detect(token)).thenReturn(TokenType.KEYCLOAK);
        when(keycloakJwtValidator.validate(token))
                .thenReturn(KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.UNKNOWN_ROLE));

        MockHttpServletRequest request = bearerRequest(token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(authResponseWriter).writeBadRequest(
                eq(response),
                eq(ErrorCode.INVALID_ROLE_TOKEN),
                eq(true),
                isNull()
        );
        verifyNoInteractions(filterChain);
    }

    @Test
    void tamperedInternalToken_doesNotAuthenticate() throws Exception {
        String token = DualAuthTestTokens.internalUser(jwtService) + "tampered";
        when(tokenTypeDetector.detect(token)).thenReturn(TokenType.INTERNAL);
        when(tokenTypeDetector.isKeycloakShaped(token)).thenReturn(false);
        MockHttpServletRequest request = bearerRequest(token);

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private static MockHttpServletRequest bearerRequest(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
