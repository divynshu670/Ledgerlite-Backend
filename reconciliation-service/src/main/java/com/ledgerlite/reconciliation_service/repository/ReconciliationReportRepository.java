//repository/ReconciliationReportRepository
package com.ledgerlite.reconciliation_service.repository;

import com.ledgerlite.reconciliation_service.entity.ReconciliationReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReconciliationReportRepository extends JpaRepository<ReconciliationReport, UUID> {
    List<ReconciliationReport> findAllByOrderByRunAtDesc();
}
