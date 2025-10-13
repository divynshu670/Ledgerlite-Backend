//outbox/OutboxMessage
package com.ledgerlite.transaction_service.outbox;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Setter
@Getter
public class OutboxMessage {
    // getters and setters
    private Long id;
    private String aggregateType;
    private UUID aggregateId;
    private String type;
    private String payload;
    private boolean published;
    private Instant createdAt;

}
