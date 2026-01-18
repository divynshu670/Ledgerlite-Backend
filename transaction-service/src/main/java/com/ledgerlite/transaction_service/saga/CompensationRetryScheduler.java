package com.ledgerlite.transaction_service.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job to periodically retry stuck compensations.
 * Runs every 5 minutes to ensure eventual consistency.
 */
@Component
public class CompensationRetryScheduler {

    private static final Logger log = LoggerFactory.getLogger(CompensationRetryScheduler.class);

    private final CompensationService compensationService;

    public CompensationRetryScheduler(CompensationService compensationService) {
        this.compensationService = compensationService;
    }

    /**
     * Retry pending compensations every 5 minutes.
     * Can be configured via application properties.
     */
    @Scheduled(fixedDelayString = "${compensation.retry.interval:300000}") // Default 5 minutes
    public void retryPendingCompensations() {
        log.debug("Starting scheduled compensation retry job");
        
        try {
            compensationService.retryPendingCompensations();
        } catch (Exception ex) {
            log.error("Error during scheduled compensation retry: {}", ex.getMessage(), ex);
        }
        
        log.debug("Finished scheduled compensation retry job");
    }
}
