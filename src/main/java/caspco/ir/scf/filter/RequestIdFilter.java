package caspco.ir.scf.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(0) // Run before other filters
public class RequestIdFilter extends OncePerRequestFilter {

    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String REQUEST_ID_MDC_KEY = "requestId";
    private static final String ENDPOINT_MDC_KEY = "endpoint";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        try {
            // Get request ID from header or generate new UUID
            String requestId = request.getHeader(REQUEST_ID_HEADER);
            if (requestId == null || requestId.isEmpty()) {
                requestId = UUID.randomUUID().toString();
            }
            
            // Set request ID in MDC
            MDC.put(REQUEST_ID_MDC_KEY, requestId);
            
            // Set endpoint in MDC
            String endpoint = request.getMethod() + " " + request.getRequestURI();
            if (request.getQueryString() != null) {
                endpoint += "?" + request.getQueryString();
            }
            MDC.put(ENDPOINT_MDC_KEY, endpoint);
            
            // Add request ID to response header
            response.setHeader(REQUEST_ID_HEADER, requestId);
            
            filterChain.doFilter(request, response);
        } finally {
            // Clear MDC after request to prevent memory leaks
            MDC.clear();
        }
    }
}

