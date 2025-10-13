// com.ledgerlite.account.controller.AccountController
package com.ledgerlite.account_service.controller;



import com.ledgerlite.account_service.dto.CreateAccountRequest;
import com.ledgerlite.account_service.entity.Account;
import com.ledgerlite.account_service.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.ledgerlite.account_service.dto.DebitCreditRequest;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
public class AccountController {
    private final AccountService svc;
    public AccountController(AccountService svc){ this.svc = svc; }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateAccountRequest r) {
        Account a = svc.create(r.getOwnerName(), r.getInitialBalance(), r.getCurrency());
        return ResponseEntity.status(201).body(a);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable UUID id) {
        return svc.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<?> balance(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getBalance(id));
    }

    // internal endpoints for transaction service
    @PostMapping("/{id}/debit")
    public ResponseEntity<?> debit(@PathVariable UUID id, @RequestBody DebitCreditRequest req) {
        try {
            svc.debit(id, req.getTransactionId(), req.getAmount());
            return ResponseEntity.ok().body("DEBIT_OK");
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/{id}/credit")
    public ResponseEntity<?> credit(@PathVariable UUID id, @RequestBody DebitCreditRequest req) {
        try {
            svc.credit(id, req.getTransactionId(), req.getAmount());
            return ResponseEntity.ok().body("CREDIT_OK");
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }
}
