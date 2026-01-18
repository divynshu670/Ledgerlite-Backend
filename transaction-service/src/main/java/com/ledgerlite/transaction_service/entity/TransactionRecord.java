//entity// TransactionRecord
package com.ledgerlite.transaction_service.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions",
        indexes = {
                @Index(name = "idx_tx_from_account", columnList = "from_account"),
                @Index(name = "idx_tx_to_account", columnList = "to_account")
        })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TransactionRecord {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(unique = true)
    private String idempotencyKey;

    @Column(nullable = false)
    private UUID fromAccount;

    @Column(nullable = false)
    private UUID toAccount;

    @Column(nullable = false, precision = 20, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String status; // PENDING | SUCCESS | FAILED

    @Column(name = "saga_state", length = 20)
    private String sagaState; // Tracks saga progress: PENDING, LEDGER_WRITTEN, ACCOUNT_DEBITED, etc.

    @Column(nullable = false)
    private Instant createdAt;

    @Column(name = "last_updated")
    private Instant lastUpdated;

    @Column(name = "compensation_details", columnDefinition = "TEXT")
    private String compensationDetails;
}
