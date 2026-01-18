package com.ledgerlite.common.logging;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Request/Response logging filter that logs incoming requests and outgoing responses
 * with correlation IDs and performance metrics.
 */
@Component
public class RequestResponseLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestResponseLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    jakarta.servlet.http.HttpServletResponse response,
                                    jakarta.servlet.FilterChain filterChain) throws ServletException, IOException {

        long startTime = System.currentTimeMillis();
        String correlationId = MDC.get("correlationId");
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
            MDC.put("correlationId", correlationId);
        }

        // Wrap request to allow multiple reads of body
        CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request);

        try {
            // Log request
            logRequest(wrappedRequest, correlationId);

            // Continue with filter chain
            ResponseWrapper responseWrapper = new ResponseWrapper(response);
            filterChain.doFilter(wrappedRequest, responseWrapper);

            // Log response
            logResponse(responseWrapper, correlationId, System.currentTimeMillis() - startTime);

        } finally {
            MDC.clear();
        }
    }

    private void logRequest(HttpServletRequest request, String correlationId) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("\nIncoming Request: ");
        sb.append("\n  Correlation ID: ").append(correlationId);
        sb.append("\n  Method: ").append(request.getMethod());
        sb.append("\n  URI: ").append(request.getRequestURI());
        if (request.getQueryString() != null) {
            sb.append("\n  Query: ").append(request.getQueryString());
        }
        sb.append("\n  Headers: ");

        // Log headers (excluding sensitive ones)
        request.getHeaderNames().asIterator().forEachRemaining(headerName -> {
            if (!isSensitiveHeader(headerName)) {
                sb.append("\n    ").append(headerName).append(": ").append(request.getHeader(headerName));
            }
        });

        if ("POST".equalsIgnoreCase(request.getMethod()) || 
            "PUT".equalsIgnoreCase(request.getMethod()) || 
            "PATCH".equalsIgnoreCase(request.getMethod())) {
            
            String body = getBodyContent(wrappedRequest);
            if (body != null && !body.trim().isEmpty()) {
                sb.append("\n  Body: ").append(body);
            }
        }

        log.info(sb.toString());
    }

    private void logResponse(ResponseWrapper response, String correlationId, long durationMs) {
        StringBuilder sb = new StringBuilder();
        sb.append("\nOutgoing Response: ");
        sb.append("\n  Correlation ID: ").append(correlationId);
        sb.append("\n  Status: ").append(response.getStatus());
        sb.append("\n  Duration: ").append(durationMs).append("ms");
        sb.append("\n  Headers: ");

        // Log response headers
        for (String headerName : response.getHeaderNames()) {
            if (!isSensitiveHeader(headerName)) {
                sb.append("\n    ").append(headerName).append(": ").append(response.getHeader(headerName));
            }
        }

        String responseBody = response.getBody();
        if (responseBody != null && !responseBody.trim().isEmpty()) {
            sb.append("\n  Body: ").append(responseBody);
        }

        log.info(sb.toString());
    }

    private boolean isSensitiveHeader(String headerName) {
        return headerName.toLowerCase().contains("authorization") ||
               headerName.toLowerCase().contains("cookie") ||
               headerName.toLowerCase().contains("x-api-key");
    }

    private String getBodyContent(CachedBodyHttpServletRequest request) throws IOException {
        String body = request.getAttribute("body") != null ? 
                     (String) request.getAttribute("body") : 
                     readBody(request.getInputStream());
        return body;
    }

    private String readBody(jakarta.servlet.ServletInputStream inputStream) throws IOException {
        StringBuilder stringBuilder = new StringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line);
            }
        }
        return stringBuilder.toString();
    }
}