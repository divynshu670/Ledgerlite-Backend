//entity/LedgerEntry
package com.ledgerlite.ledger_entries.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries",
        indexes = {
                @Index(name = "idx_ledger_account", columnList = "account_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "ux_ledger_transaction_pair", columnNames = {"transaction_id", "account_id", "type"})
        })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LedgerEntry {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID transactionId;

    @Column(nullable = false)
    private UUID accountId;

    @Column(nullable = false, precision = 20, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String type; // DEBIT or CREDIT

    @Column(nullable = false)
    private Instant createdAt;
}
