// entity/AccountUpdate
package com.ledgerlite.account_service.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_updates", uniqueConstraints = {@UniqueConstraint(columnNames = {"transactionId"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountUpdate {
    @Id
    private UUID id;
    private UUID accountId;
    private UUID transactionId; // idempotency key from transaction
    private BigDecimal amount;
    private String type; // DEBIT or CREDIT
    private Instant createdAt;
}
