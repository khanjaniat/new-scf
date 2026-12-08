package caspco.ir.scf.util;

import caspco.ir.scf.security.TokenPrincipal;
import caspco.ir.scf.security.TokenPrincipalHolder;
import caspco.ir.scf.security.TokenType;
import caspco.ir.scf.security.TokenTypeDetector;
import caspco.ir.scf.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityContextUtil {

    private final JwtService jwtService;
    private final TokenTypeDetector tokenTypeDetector;

    public String getCurrentUsername() {
        TokenPrincipal principal = TokenPrincipalHolder.getCurrent();
        if (principal != null && principal.username() != null) {
            return principal.username();
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }
        return null;
    }

    public String getCurrentUsername(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.username() != null) {
            return principal.username();
        }

        String username = getCurrentUsername();
        if (username != null) {
            return username;
        }

        return extractFromInternalJwt(request, jwtService::extractUsername);
    }

    public Long getCurrentUserId(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null) {
            return principal.userId();
        }

        return extractFromInternalJwt(request, jwtService::extractUserId);
    }

    public String getCurrentUserRole(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.role() != null) {
            return principal.role();
        }

        return extractFromInternalJwt(request, jwtService::extractRole);
    }

    public Long getCurrentCompanyId(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null) {
            return principal.companyId();
        }

        return extractFromInternalJwt(request, jwtService::extractCompanyId);
    }

    public Long getCurrentBranchId(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null) {
            return principal.branchId();
        }

        return extractFromInternalJwt(request, jwtService::extractBranchId);
    }

    public String getCurrentDisplayName(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.displayName() != null && !principal.displayName().isBlank()) {
            return principal.displayName();
        }
        return null;
    }

    public String getCurrentBranchCode(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.branchCode() != null && !principal.branchCode().isBlank()) {
            return principal.branchCode().trim();
        }
        return null;
    }

    public String getCurrentBranchName(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.branchName() != null && !principal.branchName().isBlank()) {
            return principal.branchName();
        }
        return null;
    }

    public String getCurrentPosition(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.position() != null && !principal.position().isBlank()) {
            return principal.position();
        }
        return null;
    }

    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated();
    }


    public boolean hasValidAdminContext(HttpServletRequest request) {
        if (getCurrentUserId(request) != null) {
            return true;
        }

        TokenPrincipal principal = resolvePrincipal(request);
        if (principal == null) {
            return false;
        }

        return principal.source() == TokenType.KEYCLOAK
                && "ADMIN".equalsIgnoreCase(principal.role())
                && principal.username() != null
                && !principal.username().isBlank();
    }


    public boolean hasValidBranchContext(HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null) {
            if (!("BRANCH".equalsIgnoreCase(principal.role()) || "BRANCHM".equalsIgnoreCase(principal.role())
                    || "BRANCHH".equalsIgnoreCase(principal.role()))) {
                return false;
            }
            if (principal.source() == TokenType.KEYCLOAK) {
                return principal.branchId() != null
                        && principal.username() != null
                        && !principal.username().isBlank();
            }
            return principal.companyId() != null;
        }

        if (!("BRANCH".equalsIgnoreCase(getCurrentUserRole(request))
                || "BRANCHM".equalsIgnoreCase(getCurrentUserRole(request))
                || "BRANCHH".equalsIgnoreCase(getCurrentUserRole(request)))) {
            return false;
        }
        return getCurrentCompanyId(request) != null;
    }


    public boolean hasValidStaffContext(HttpServletRequest request) {
        if (getCurrentUserId(request) != null) {
            return true;
        }
        return hasValidAdminContext(request) || hasValidBranchContext(request);
    }

    private static TokenPrincipal resolvePrincipal(HttpServletRequest request) {
        if (request != null) {
            TokenPrincipal principal = TokenPrincipalHolder.get(request);
            if (principal != null) {
                return principal;
            }
        }
        return TokenPrincipalHolder.getCurrent();
    }

    private <T> T extractFromInternalJwt(HttpServletRequest request, JwtClaimExtractor<T> extractor) {
        try {
            String jwt = extractBearerToken(request != null ? request.getHeader("Authorization") : null);
            if (jwt == null || isKeycloakToken(jwt, request)) {
                return null;
            }
            return extractor.extract(jwt);
        } catch (Exception e) {
            log.warn("Error extracting claim from internal JWT: {}", e.getMessage());
        }
        return null;
    }

    private boolean isKeycloakToken(String jwt, HttpServletRequest request) {
        TokenPrincipal principal = resolvePrincipal(request);
        if (principal != null && principal.source() == TokenType.KEYCLOAK) {
            return true;
        }
        return tokenTypeDetector.detect(jwt) == TokenType.KEYCLOAK;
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

    @FunctionalInterface
    private interface JwtClaimExtractor<T> {
        T extract(String jwt);
    }
}
