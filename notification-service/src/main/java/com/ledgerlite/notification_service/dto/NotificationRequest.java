//dto//NotificationRequest
package com.ledgerlite.notification_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Manual send endpoint for testing templates.
 */
@Data
public class NotificationRequest {
    @NotBlank
    private String channel; // e.g., "EMAIL", "SMS", "CONSOLE"
    @NotBlank
    private String recipient; // e.g., email address or phone or userId
    @NotBlank
    private String template; // simple template id or free text
    @NotNull
    private Object data; // arbitrary payload (can be string, map)
}
