//entity/OtpEntity
package com.ledgerlite.auth.entity;

import jakarta.persistence.*;
import lombok.*;


import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "otps")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OtpEntity {
    @Id
    @Column(nullable=false, updatable=false)
    private UUID id;
    @Column(name="user_id")
    private UUID userId;
    @Column(name="purpose")
    private String purpose;
    @Column(name="code_hash", nullable=false)
    private String codeHash;
    @Column(name="expires_at", nullable=false)
    private Instant expiresAt;
    @Column(name="attempts")
    private int attempts;
    @Column(name="consumed")
    private boolean consumed;
}
