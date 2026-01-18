package com.ledgerlite.common.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Custom health indicator for checking downstream service availability.
 * Used by services that depend on other microservices.
 */
@Component
public class DownstreamServiceHealthIndicator implements HealthIndicator {

    private final RestTemplate restTemplate;
    private final Map<String, String> serviceUrls;
    private static final int TIMEOUT_MS = 3000;

    public DownstreamServiceHealthIndicator(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.serviceUrls = new HashMap<>();
    }

    /**
     * Register a downstream service to monitor
     */
    public void registerService(String serviceName, String healthUrl) {
        serviceUrls.put(serviceName, healthUrl);
    }

    @Override
    public Health health() {
        Map<String, Object> details = new HashMap<>();
        boolean allHealthy = true;

        for (Map.Entry<String, String> entry : serviceUrls.entrySet()) {
            String serviceName = entry.getKey();
            String healthUrl = entry.getValue();
            
            Instant start = Instant.now();
            try {
                // Check if service responds within timeout
                restTemplate.getForObject(healthUrl, String.class);
                long responseTime = Duration.between(start, Instant.now()).toMillis();
                
                details.put(serviceName, Map.of(
                    "status", "UP",
                    "responseTime", responseTime + "ms"
                ));
                
            } catch (Exception ex) {
                allHealthy = false;
                details.put(serviceName, Map.of(
                    "status", "DOWN",
                    "error", ex.getMessage()
                ));
            }
        }

        if (allHealthy) {
            return Health.up().withDetails(details).build();
        } else {
            return Health.down().withDetails(details).build();
        }
    }
}
