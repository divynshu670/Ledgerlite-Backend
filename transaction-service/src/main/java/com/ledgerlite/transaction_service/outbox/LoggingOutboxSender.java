//outbox/LoggingOutboxSender
package com.ledgerlite.transaction_service.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingOutboxSender implements OutboxSender {
    private final Logger log = LoggerFactory.getLogger(LoggingOutboxSender.class);

    @Override
    public boolean send(OutboxMessage message) {
        // Placeholder sender — logs the payload. Replace with Kafka producer when you add dependency.
        try {
            log.info("Outbox send - id={}, type={}, aggregate={}, payload={}", message.getId(), message.getType(), message.getAggregateId(), message.getPayload());
            return true;
        } catch (Exception e) {
            log.error("Failed to send outbox id={}: {}", message.getId(), e.getMessage());
            return false;
        }
    }
}
