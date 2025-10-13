//entity/RefreshToken

package com.ledgerlite.auth.entity;


import jakarta.persistence.*;
import lombok.*;


import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "refresh_tokens")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RefreshToken {
    @Id
    @Column(nullable=false, updatable=false)
    private UUID id;
    @Column(name="user_id", nullable=false)
    private UUID userId;
    @Column(name="token_hash", nullable=false)
    private String tokenHash;
    @Column(name="expires_at", nullable=false)
    private Instant expiresAt;
    @Column(name="revoked", nullable=false)
    private boolean revoked;
}
