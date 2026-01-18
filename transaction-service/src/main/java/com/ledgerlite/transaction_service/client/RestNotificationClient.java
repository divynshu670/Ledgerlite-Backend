package com.ledgerlite.transaction_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class RestNotificationClient implements NotificationClient {

    private final RestTemplate restTemplate;
    private final String notificationServiceBaseUrl;

    public RestNotificationClient(RestTemplate restTemplate,
                                  @Value("${services.notification-url}") String notificationServiceBaseUrl) {
        this.restTemplate = restTemplate;
        this.notificationServiceBaseUrl = notificationServiceBaseUrl;
    }

    @Override
    public void sendTransferCompleted(UUID transactionId, UUID fromAccount, UUID toAccount, BigDecimal amount, Instant occurredAt) {
        Map<String, Object> event = Map.of(
                "type", "TRANSFER_COMPLETED",
                "transactionId", transactionId,
                "fromAccount", fromAccount,
                "toAccount", toAccount,
                "amount", amount,
                "occurredAt", occurredAt
        );
        restTemplate.postForObject(notificationServiceBaseUrl + "/events", event, Object.class);
    }
}
