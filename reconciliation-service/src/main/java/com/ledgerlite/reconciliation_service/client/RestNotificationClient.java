package com.ledgerlite.reconciliation_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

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
    public void sendReconciliationIssueFound(UUID reportId, int mismatches, Instant runAt) {
        Map<String, Object> event = Map.of(
                "type", "RECONCILIATION_ISSUE_FOUND",
                "payload", Map.of(
                        "reportId", reportId,
                        "mismatches", mismatches,
                        "runAt", runAt.toString()
                )
        );
        restTemplate.postForObject(notificationServiceBaseUrl + "/events", event, Object.class);
    }
}
