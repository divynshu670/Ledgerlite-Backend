//entity/Account
package com.ledgerlite.account_service.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Account {
    @Id
    private UUID id;
    private String ownerName;
    private BigDecimal balance;
    private String currency;
    private Instant createdAt;
    private String status;
}
