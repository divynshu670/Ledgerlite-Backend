//controller//TransactionController
package com.ledgerlite.transaction_service.controller;

import com.ledgerlite.transaction_service.dto.TransactionResponse;
import com.ledgerlite.transaction_service.dto.TransferRequest;
import com.ledgerlite.transaction_service.entity.TransactionRecord;
import com.ledgerlite.transaction_service.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService svc;

    public TransactionController(TransactionService svc) {
        this.svc = svc;
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@Valid @RequestBody TransferRequest req) {
        try {
            TransactionRecord tx = svc.transfer(req);
            TransactionResponse resp = toResponse(tx);
            return ResponseEntity.ok(resp);
        } catch (RuntimeException ex) {
            String msg = ex.getMessage();
            if (msg != null && msg.contains("INSUFFICIENT_FUNDS")) {
                return ResponseEntity.status(409).body(java.util.Map.of("error", "INSUFFICIENT_FUNDS", "message", msg));
            }
            return ResponseEntity.status(500).body(java.util.Map.of("error", "TRANSFER_FAILED", "message", ex.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTx(@PathVariable UUID id) {
        return svc.findById(id).map(tx -> ResponseEntity.ok(toResponse(tx))).orElse(ResponseEntity.notFound().build());
    }

    private TransactionResponse toResponse(TransactionRecord tx) {
        TransactionResponse r = new TransactionResponse();
        r.setId(tx.getId());
        r.setIdempotencyKey(tx.getIdempotencyKey());
        r.setFromAccount(tx.getFromAccount());
        r.setToAccount(tx.getToAccount());
        r.setAmount(tx.getAmount());
        r.setStatus(tx.getStatus());
        r.setCreatedAt(tx.getCreatedAt());
        return r;
    }
}
