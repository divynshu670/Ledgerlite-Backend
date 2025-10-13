// ledger-service/src/main/java/com/ledgerlite/ledger/controller/LedgerController.java
package com.ledgerlite.ledger_entries.controller;


import com.ledgerlite.ledger_entries.dto.LedgerEntryDto;
import com.ledgerlite.ledger_entries.entity.LedgerEntry;
import com.ledgerlite.ledger_entries.service.LedgerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/ledger")
public class LedgerController {

    private final LedgerService service;

    public LedgerController(LedgerService service) {
        this.service = service;
    }

    /**
     * Write ledger entries for a transaction (DEBIT + CREDIT). Validates invariant and writes atomically.
     * If transactionId already present, returns existing entries (idempotent).
     */
    @PostMapping("/entries")
    public ResponseEntity<?> writeEntries(@Valid @RequestBody LedgerEntryDto dto) {
        List<LedgerEntry> out = service.writeEntries(dto);
        return ResponseEntity.ok(out);
    }

    @GetMapping("/transactions/{txId}")
    public ResponseEntity<?> byTransaction(@PathVariable UUID txId) {
        List<LedgerEntry> out = service.entriesByTransaction(txId);
        if (out == null || out.isEmpty()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(out);
    }

    @GetMapping("/accounts/{accountId}/entries")
    public ResponseEntity<?> byAccount(@PathVariable UUID accountId) {
        List<LedgerEntry> out = service.entriesByAccount(accountId);
        return ResponseEntity.ok(out);
    }
}
