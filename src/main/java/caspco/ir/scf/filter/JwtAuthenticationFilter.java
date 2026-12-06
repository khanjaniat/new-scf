package caspco.ir.scf.filter;

import caspco.ir.scf.config.SecurityAuthResponseWriter;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.security.BranchContext;
import caspco.ir.scf.security.BranchContextResolver;
import caspco.ir.scf.security.KeycloakJwtValidator;
import caspco.ir.scf.security.KeycloakTokenClaims;
import caspco.ir.scf.security.KeycloakValidationResult;
import caspco.ir.scf.security.TokenPrincipal;
import caspco.ir.scf.security.TokenPrincipalHolder;
import caspco.ir.scf.security.TokenType;
import caspco.ir.scf.security.TokenTypeDetector;
import caspco.ir.scf.service.JwtService;
import caspco.ir.scf.util.RequestContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Long DEFAULT_STAFF_COMPANY_ID = 1L;

    private final JwtService jwtService;
    private final TokenTypeDetector tokenTypeDetector;
    private final KeycloakJwtValidator keycloakJwtValidator;
    private final BranchContextResolver branchContextResolver;
    private final SecurityAuthResponseWriter authResponseWriter;

    private sealed interface AuthenticationAttempt permits AuthenticationAttempt.Success, AuthenticationAttempt.Unauthenticated,
            AuthenticationAttempt.Rejected {
        record Success(TokenPrincipal principal) implements AuthenticationAttempt {
        }

        record Rejected(ErrorCode errorCode, boolean forceLogout, String message) implements AuthenticationAttempt {
        }

        record Unauthenticated() implements AuthenticationAttempt {
            static final Unauthenticated INSTANCE = new Unauthenticated();
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/api/monitoring/") || uri.startsWith("/api/system/");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        final String jwt = extractBearerToken(request.getHeader("Authorization"));
        if (jwt == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            TokenType tokenType = tokenTypeDetector.detect(jwt);
            AuthenticationAttempt attempt = authenticate(jwt, tokenType);
            if (attempt instanceof AuthenticationAttempt.Success success) {
                setAuthentication(request, success.principal());
            } else if (attempt instanceof AuthenticationAttempt.Rejected rejected) {
                if (rejected.errorCode() == ErrorCode.INVALID_ROLE_TOKEN
                        || rejected.errorCode() == ErrorCode.INVALID_BRANCH_TOKEN) {
                    authResponseWriter.writeBadRequest(response, rejected.errorCode(),
                            rejected.forceLogout(), rejected.message());
                } else {
                    authResponseWriter.writeUnauthorized(response, rejected.errorCode(),
                            rejected.forceLogout(), rejected.message());
                }
                return;
            }
        } catch (Exception e) {
            logger.error("Cannot set user authentication: {}", e);
        }

        filterChain.doFilter(request, response);
    }

    private AuthenticationAttempt authenticate(String jwt, TokenType tokenType) {
        if (tokenType == TokenType.KEYCLOAK) {
            return authenticateKeycloak(jwt);
        }

        Optional<TokenPrincipal> internalPrincipal = authenticateInternal(jwt);
        if (internalPrincipal.isPresent()) {
            return new AuthenticationAttempt.Success(internalPrincipal.get());
        }

        if (tokenTypeDetector.isKeycloakShaped(jwt)) {
            logger.warn("Internal JWT validation failed; retrying as Keycloak token");
            return authenticateKeycloak(jwt);
        }

        return AuthenticationAttempt.Unauthenticated.INSTANCE;
    }

    private AuthenticationAttempt authenticateKeycloak(String jwt) {
        KeycloakValidationResult validationResult = keycloakJwtValidator.validate(jwt);
        if (validationResult instanceof KeycloakValidationResult.Failure failure) {
            if (failure.reason() == KeycloakValidationResult.FailureReason.UNKNOWN_ROLE) {
                return new AuthenticationAttempt.Rejected(ErrorCode.INVALID_ROLE_TOKEN, true, null);
            }
            logger.warn("Invalid Keycloak token detected");
            return AuthenticationAttempt.Unauthenticated.INSTANCE;
        }

        KeycloakTokenClaims tokenClaims = ((KeycloakValidationResult.Success) validationResult).claims();

        Optional<BranchContext> branchContext = Optional.empty();
        if ("BRANCH".equalsIgnoreCase(tokenClaims.role()) || "BRANCHM".equalsIgnoreCase(tokenClaims.role()) ||
                "BRANCHH".equalsIgnoreCase(tokenClaims.role())) {
            branchContext = branchContextResolver.resolve(tokenClaims.branchCode());

            if (branchContext.isEmpty()) {
                String branchCode = tokenClaims.branchCode();
                logger.error("Keycloak BRANCH token rejected: branch code '"
                        + branchCode + "' not found");
                String message = (branchCode == null || branchCode.isBlank())
                        ? ErrorCode.INVALID_BRANCH_TOKEN.getMessage()
                        : "شعبه " + branchCode.trim() + " معتبر نمی باشد و در سامانه وجود ندارد";
                return new AuthenticationAttempt.Rejected(ErrorCode.INVALID_BRANCH_TOKEN, true, message);
            }
        }

        Long branchId = branchContext.map(BranchContext::branchId).orElse(null);
        Long companyId = resolveStaffCompanyId(tokenClaims, branchContext);

        return new AuthenticationAttempt.Success(new TokenPrincipal(
                TokenType.KEYCLOAK,
                tokenClaims.username(),
                tokenClaims.role(),
                tokenClaims.userId(),
                companyId,
                branchId,
                tokenClaims.branchCode(),
                tokenClaims.displayName(),
                tokenClaims.branchName(),
                tokenClaims.position()
        ));
    }

    private static Long resolveStaffCompanyId(KeycloakTokenClaims claims, Optional<BranchContext> branchContext) {
        if (!isStaffRole(claims.role())) {
            return claims.companyId();
        }

        Long companyId = claims.companyId();
        if (companyId == null) {
            companyId = branchContext.map(BranchContext::companyId).orElse(null);
        }
        if (companyId == null) {
            companyId = DEFAULT_STAFF_COMPANY_ID;
        }
        return companyId;
    }

    private static boolean isStaffRole(String role) {
        return "ADMIN".equalsIgnoreCase(role) || "BRANCH".equalsIgnoreCase(role)
                || "BRANCHM".equalsIgnoreCase(role) || "BRANCHH".equalsIgnoreCase(role);
    }

    private Optional<TokenPrincipal> authenticateInternal(String jwt) {
        if (!jwtService.isTokenValid(jwt)) {
            return Optional.empty();
        }

        final String username = jwtService.extractUsername(jwt);
        if (username == null || !jwtService.validateToken(jwt, username)) {
            return Optional.empty();
        }

        return Optional.of(new TokenPrincipal(
                TokenType.INTERNAL,
                username,
                jwtService.extractRole(jwt),
                jwtService.extractUserId(jwt),
                jwtService.extractCompanyId(jwt),
                jwtService.extractBranchId(jwt),
                null,
                null,
                null,
                null
        ));
    }

    private void setAuthentication(HttpServletRequest request, TokenPrincipal principal) {
        String authorityRole = normalizeRoleForSpringAuthority(principal.role());
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + authorityRole)
        );

        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                principal.username(),
                null,
                authorities
        );
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);

        if (principal.userId() != null) {
            RequestContext.setUserId(principal.userId().toString());
        }

        TokenPrincipalHolder.set(request, principal);
    }

    private static String normalizeRoleForSpringAuthority(String raw) {
        if (raw == null || raw.isBlank()) {
            return "USER";
        }
        String s = raw.trim();
        if (s.length() >= 5 && s.regionMatches(true, 0, "ROLE_", 0, 5)) {
            s = s.substring(5).trim();
        }
        if (!s.isEmpty() && s.chars().allMatch(Character::isDigit)) {
            try {
                return switch (Integer.parseInt(s)) {
                    case 1 -> "ADMIN";
                    case 2 -> "BRANCH";
                    case 3 -> "USER";
                    case 4 -> "BRANCHM";
                    case 5 -> "BRANCHH";
                    case 0 -> "SYSTEM";
                    default -> s;

                };
            } catch (NumberFormatException e) {
                return s.toUpperCase(Locale.ROOT);
            }
        }
        return s.toUpperCase(Locale.ROOT);
    }

    private static String extractBearerToken(String authHeader) {
        if (authHeader == null || authHeader.length() < 7
                || !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = authHeader.substring(7).trim();
        if (token.startsWith("\"") && token.endsWith("\"") && token.length() >= 2) {
            token = token.substring(1, token.length() - 1).trim();
        }
        return token.isEmpty() ? null : token;
    }
}
