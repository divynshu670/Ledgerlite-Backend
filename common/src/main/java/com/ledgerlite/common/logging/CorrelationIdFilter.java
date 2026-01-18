package com.ledgerlite.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filter that adds correlation ID to MDC for distributed tracing.
 * Correlation IDs flow through all logs for a single request.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    public static final String CORRELATION_ID_MDC_KEY = "correlationId";
    public static final String REQUEST_ID_MDC_KEY = "requestId";
    public static final String USER_ID_MDC_KEY = "userId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        try {
            // Get or generate correlation ID
            String correlationId = extractCorrelationId(request);
            
            // Generate unique request ID
            String requestId = UUID.randomUUID().toString();

            // Add to MDC (will be automatically included in all log statements)
            MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
            MDC.put(REQUEST_ID_MDC_KEY, requestId);
            
            // Extract user ID from JWT if available (can be set by auth filter)
            String userId = extractUserId(request);
            if (userId != null) {
                MDC.put(USER_ID_MDC_KEY, userId);
            }

            // Add to response headers for client visibility
            response.addHeader(CORRELATION_ID_HEADER, correlationId);
            response.addHeader("X-Request-ID", requestId);

            filterChain.doFilter(request, response);

        } finally {
            // Always clean up MDC to prevent memory leaks
            MDC.clear();
        }
    }

    /**
     * Extract correlation ID from request header or generate new one.
     */
    private String extractCorrelationId(HttpServletRequest request) {
        String correlationId = request.getHeader(CORRELATION_ID_HEADER);
        
        if (correlationId == null || correlationId.trim().isEmpty()) {
            // No correlation ID provided, generate new one
            correlationId = UUID.randomUUID().toString();
        }
        
        return correlationId;
    }

    /**
     * Extract user ID from request attributes (set by authentication filter).
     */
    private String extractUserId(HttpServletRequest request) {
        // This can be set by JWT authentication filter
        Object userId = request.getAttribute("userId");
        return userId != null ? userId.toString() : null;
    }
}
