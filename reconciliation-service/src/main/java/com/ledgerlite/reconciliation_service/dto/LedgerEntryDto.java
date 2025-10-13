//dto/LedgerEntryDto
package com.ledgerlite.reconciliation_service.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class LedgerEntryDto {
    private UUID id;
    private UUID transactionId;
    private UUID accountId;
    private BigDecimal amount;
    private String type; // DEBIT | CREDIT
    private Instant createdAt;
}
