package com.ledgerlite.transaction_service.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Primary
@Component
@ConditionalOnProperty(prefix = "outbox.kafka", name = "enabled", havingValue = "true")
public class KafkaOutboxSender implements OutboxSender {
    private final Logger log = LoggerFactory.getLogger(KafkaOutboxSender.class);
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;
    private final long sendTimeoutMs;

    public KafkaOutboxSender(KafkaTemplate<String, String> kafkaTemplate,
                             ObjectMapper objectMapper,
                             @Value("${outbox.kafka.topic:ledger-events}") String topic,
                             @Value("${outbox.kafka.send-timeout-ms:5000}") long sendTimeoutMs) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
        this.sendTimeoutMs = sendTimeoutMs;
    }

    @Override
    public boolean send(OutboxMessage message) {
        try {
            String key = (message.getAggregateId() != null) ? message.getAggregateId().toString() : UUID.randomUUID().toString();
            String payload = message.getPayload();

            var future = kafkaTemplate.send(topic, key, payload);
            // Wait for send result (synchronous acknowledgement) with timeout
            SendResult<String, String> result = future.get(sendTimeoutMs, TimeUnit.MILLISECONDS);
            RecordMetadata metadata = result.getRecordMetadata();
            log.info("Kafka send success outboxId={}, partition={}, offset={}",
                    message.getId(), metadata.partition(), metadata.offset());
            return true;
        } catch (Exception e) {
            log.error("Kafka send failed for outboxId {}: {}", message.getId(), e.getMessage(), e);
            return false;
        }
    }
}
