//dto/AccountDto
package com.ledgerlite.reconciliation_service.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Lightweight account shape expected from Account service.
 * NOTE: Ensure your Account service exposes GET /accounts (list) returning this shape.
 */
@Data
public class AccountDto {
    private UUID id;
    private String ownerName;
    private BigDecimal balance;
    private String currency;
}
