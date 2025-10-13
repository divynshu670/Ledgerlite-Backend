//dto//EventDto
package com.ledgerlite.notification_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Generic event shape. Producers (Transaction service, Auth service) should send events in this format.
 */
@Data
public class EventDto {
    @NotBlank
    private String type; // e.g., TRANSFER_COMPLETED, OTP_SENT

    // domain-specific payload, free-form
    @NotNull
    private Map<String, Object> payload;

    // optional: correlation or transaction id
    private UUID transactionId;
    private Instant occurredAt;
}
