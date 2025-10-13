//entity/UserEntity
package com.ledgerlite.auth.entity;

import jakarta.persistence.*;
import lombok.*;


import java.time.Instant;
import java.util.UUID;


@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserEntity {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "name")
    private String name;

    @Column(name = "roles")
    private String roles; // e.g. "ROLE_USER"

    @Column(name = "created_at")
    private Instant createdAt;
}
