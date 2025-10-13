//dto//TransactionResponse
package com.ledgerlite.transaction_service.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class TransactionResponse {
    private UUID id;
    private String idempotencyKey;
    private UUID fromAccount;
    private UUID toAccount;
    private BigDecimal amount;
    private String status;
    private Instant createdAt;
}
