package com.ledgerlite.transaction_service.config;

import com.ledgerlite.common.health.DownstreamServiceHealthIndicator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Configuration for health checks including downstream service monitoring.
 */
@Configuration
public class HealthCheckConfig {

    @Value("${account.service.base-url}")
    private String accountServiceUrl;

    @Value("${ledger.service.base-url}")
    private String ledgerServiceUrl;

    @Bean
    public HealthIndicator downstreamServicesHealth(RestTemplate restTemplate) {
        DownstreamServiceHealthIndicator indicator = new DownstreamServiceHealthIndicator(restTemplate);
        
        // Register downstream services to monitor
        indicator.registerService("account-service", accountServiceUrl + "/actuator/health");
        indicator.registerService("ledger-service", ledgerServiceUrl + "/actuator/health");
        
        return indicator;
    }
}
