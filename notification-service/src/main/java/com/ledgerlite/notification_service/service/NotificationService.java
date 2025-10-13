//service//NotificationService
package com.ledgerlite.notification_service.service;

import com.ledgerlite.notification_service.dto.EventDto;
import com.ledgerlite.notification_service.dto.NotificationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Mock notification service. In production replace the internal methods to integrate with a real provider.
 */
@Service
public class NotificationService {

    private final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /**
     * Handle incoming domain event.
     * This function decides what templates to use and "sends" (mock) notifications.
     */
    public void handleEvent(EventDto event) {
        String type = event.getType();
        Map<String, Object> payload = event.getPayload();

        switch (type) {
            case "TRANSFER_COMPLETED" -> handleTransferCompleted(event);
            case "OTP_SENT" -> handleOtpSent(event);
            default -> {
                // Generic handler
                log.info("[NOTIF] Unknown event type '{}'. Payload: {}", type, payload);
                System.out.println("[NOTIF] Received event: " + type + " payload=" + payload);
            }
        }
    }

    private void handleTransferCompleted(EventDto e) {
        Map<String, Object> payload = e.getPayload();
        Object tx = e.getTransactionId();
        Object from = payload.get("fromAccount");
        Object to = payload.get("toAccount");
        Object amount = payload.get("amount");

        String message = String.format("Transfer completed: tx=%s from=%s to=%s amount=%s", tx, from, to, amount);
        // Mock send: log + print
        log.info("[NOTIF][TRANSFER_COMPLETED] {}", message);
        System.out.println("[MOCK-SEND] " + message);
    }

    private void handleOtpSent(EventDto e) {
        Map<String, Object> payload = e.getPayload();
        Object purpose = payload.get("purpose");
        Object contact = payload.get("contact"); // email or phone if provided
        Object otp = payload.get("otp"); // if sender included raw code for mock

        String message = String.format("OTP sent: purpose=%s to=%s (otp=%s)", purpose, contact, otp);
        log.info("[NOTIF][OTP_SENT] {}", message);
        System.out.println("[MOCK-OTP] " + message);
    }

    /**
     * Manual send API used for testing.
     * This just logs and prints the message depending on channel.
     */
    public void send(NotificationRequest req) {
        String channel = req.getChannel().toUpperCase();
        String recipient = req.getRecipient();
        String template = req.getTemplate();
        Object data = req.getData();

        String formatted = String.format("Sending via %s to %s: template=%s data=%s", channel, recipient, template, data);
        log.info("[NOTIF][MANUAL] {}", formatted);
        System.out.println("[MOCK-SEND-MANUAL] " + formatted);
    }
}
