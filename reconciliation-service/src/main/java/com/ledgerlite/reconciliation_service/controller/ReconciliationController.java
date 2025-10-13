//controller/ReconciliationController.java
package com.ledgerlite.reconciliation_service.controller;


import com.ledgerlite.reconciliation_service.entity.ReconciliationReport;
import com.ledgerlite.reconciliation_service.service.ReconciliationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/reconciliation")
public class ReconciliationController {

    private final ReconciliationService svc;

    public ReconciliationController(ReconciliationService svc) {
        this.svc = svc;
    }

    /**
     * Trigger reconciliation run now (sync). Returns the saved report summary.
     */
    @PostMapping("/run")
    public ResponseEntity<?> runNow() {
        ReconciliationReport r = svc.runReconciliationAndSave();
        return ResponseEntity.ok(r);
    }

    /**
     * List recent reports (latest first).
     */
    @GetMapping("/report")
    public ResponseEntity<List<ReconciliationReport>> listReports() {
        return ResponseEntity.ok(svc.getReports());
    }

    @GetMapping("/report/{id}")
    public ResponseEntity<?> getReport(@PathVariable UUID id) {
        return svc.getReportById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
