//outbox/OutboxSender
package com.ledgerlite.transaction_service.outbox;

public interface OutboxSender {
    /**
     * Send the outbox message. Return true if sent successfully, false otherwise.
     * Implementations can publish to Kafka or other messaging systems.
     */
    boolean send(OutboxMessage message);
}
