package caspco.ir.scf.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class TokenPrincipalHolder {

    private static final String ATTRIBUTE_NAME = TokenPrincipalHolder.class.getName() + ".TOKEN_PRINCIPAL";

    private TokenPrincipalHolder() {
    }

    public static void set(HttpServletRequest request, TokenPrincipal principal) {
        if (request != null && principal != null) {
            request.setAttribute(ATTRIBUTE_NAME, principal);
        }
    }

    public static TokenPrincipal get(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        Object value = request.getAttribute(ATTRIBUTE_NAME);
        return value instanceof TokenPrincipal principal ? principal : null;
    }

    public static TokenPrincipal getCurrent() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        return get(attributes.getRequest());
    }
}
