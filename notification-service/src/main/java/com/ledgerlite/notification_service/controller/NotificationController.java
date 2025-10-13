//controller//NotificationController
package com.ledgerlite.notification_service.controller;

import com.ledgerlite.notification_service.dto.EventDto;
import com.ledgerlite.notification_service.dto.NotificationRequest;
import com.ledgerlite.notification_service.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class NotificationController {

    private final NotificationService svc;

    public NotificationController(NotificationService svc) {
        this.svc = svc;
    }

    /**
     * Receive events from other services (Transaction, Auth).
     * Example events: TRANSFER_COMPLETED, OTP_SENT
     */
    @PostMapping("/events")
    public ResponseEntity<?> handleEvent(@Valid @RequestBody EventDto event) {
        svc.handleEvent(event);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }

    /**
     * Manual notification send for testing templates.
     * Body: { channel, recipient, template, data }
     */
    @PostMapping("/notifications/send")
    public ResponseEntity<?> sendManual(@Valid @RequestBody NotificationRequest req) {
        svc.send(req);
        return ResponseEntity.ok().body(java.util.Map.of("sent", true));
    }
}
