package com.ledgerlite.common.logging;

import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * RestTemplate interceptor that propagates correlation ID to downstream services.
 * This ensures distributed tracing across microservices.
 */
public class CorrelationIdInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {

        // Get correlation ID from MDC
        String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
        
        if (correlationId != null) {
            // Add correlation ID to outgoing request headers
            request.getHeaders().add(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        }

        // Also propagate request ID if available
        String requestId = MDC.get(CorrelationIdFilter.REQUEST_ID_MDC_KEY);
        if (requestId != null) {
            request.getHeaders().add("X-Request-ID", requestId);
        }

        return execution.execute(request, body);
    }
}
