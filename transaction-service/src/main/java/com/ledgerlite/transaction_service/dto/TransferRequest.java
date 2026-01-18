//dto//TransactionRequest
package com.ledgerlite.transaction_service.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class TransferRequest {
    
    @NotNull(message = "Source account is required")
    private UUID fromAccount;

    @NotNull(message = "Destination account is required")
    private UUID toAccount;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @DecimalMax(value = "10000000.00", message = "Amount too large (max: 10,000,000)")
    @Digits(integer = 10, fraction = 2, message = "Invalid amount format (max 10 digits, 2 decimals)")
    private BigDecimal amount;

    @Size(max = 100, message = "Idempotency key too long (max: 100 characters)")
    private String idempotencyKey;  // optional but recommended
}
