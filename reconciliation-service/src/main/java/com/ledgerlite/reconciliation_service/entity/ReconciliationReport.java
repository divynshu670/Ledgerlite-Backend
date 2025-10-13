//entity/ReconciliationReport.java
package com.ledgerlite.reconciliation_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_reports")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReconciliationReport {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false)
    private Instant runAt;

    @Column(nullable = false)
    private int accountsChecked;

    @Column(nullable = false)
    private int mismatches;

    // JSON/text blob describing mismatches (simple string for portability)
    @Lob
    @Column(columnDefinition = "CLOB")
    private String issues;

    @Column(nullable = false)
    private Instant createdAt;
}
