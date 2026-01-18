//entity/ReconciliationReport.java
package com.ledgerlite.reconciliation_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_runs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReconciliationReport {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "run_name")
    private String runName;

    @Column(name = "started_at", nullable = false)
    private Instant runAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(nullable = false)
    private String status;

    // Store details as JSON string (compatible with JSONB in PostgreSQL)
    @Column(name = "details", columnDefinition = "TEXT")
    private String issues;

    // Computed fields for backward compatibility
    @Transient
    private int accountsChecked;

    @Transient
    private int mismatches;

    @Column(name = "started_at", insertable = false, updatable = false)
    private Instant createdAt;
}
