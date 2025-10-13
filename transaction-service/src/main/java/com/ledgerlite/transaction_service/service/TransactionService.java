// service//TransactionService
package com.ledgerlite.transaction_service.service;

import com.ledgerlite.transaction_service.dto.TransferRequest;
import com.ledgerlite.transaction_service.entity.TransactionRecord;
import com.ledgerlite.transaction_service.repository.TransactionRepository;
import com.ledgerlite.transaction_service.outbox.OutboxRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class TransactionService {

    private final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository txRepo;
    private final RestTemplate rest;
    private final String accountUrl;
    private final String ledgerUrl;
    private final String notificationUrl;
    private final OutboxRepository outboxRepo; // <--- added field

    // Constructor: note OutboxRepository is injected and assigned
    public TransactionService(TransactionRepository txRepo,
                              RestTemplate rest,
                              OutboxRepository outboxRepo,
                              @Value("${services.account-url}") String accountUrl,
                              @Value("${services.ledger-url}") String ledgerUrl,
                              @Value("${services.notification-url}") String notificationUrl) {
        this.txRepo = txRepo;
        this.rest = rest;
        this.outboxRepo = outboxRepo;
        this.accountUrl = accountUrl;
        this.ledgerUrl = ledgerUrl;
        this.notificationUrl = notificationUrl;
    }

    /**
     * Orchestrates a transfer. Implements idempotency, ledger write, account updates,
     * compensation on partial failures and emits a notification on success.
     */
    @Transactional
    public TransactionRecord transfer(TransferRequest req) {
        // 1) Idempotency: return existing if idempotencyKey found
        if (req.getIdempotencyKey() != null) {
            Optional<TransactionRecord> existing = txRepo.findByIdempotencyKey(req.getIdempotencyKey());
            if (existing.isPresent()) {
                log.info("Idempotent request found for key={}, returning existing tx {}", req.getIdempotencyKey(), existing.get().getId());
                return existing.get();
            }
        }

        // 2) Create PENDING transaction
        TransactionRecord tx = TransactionRecord.builder()
                .id(UUID.randomUUID())
                .idempotencyKey(req.getIdempotencyKey())
                .fromAccount(req.getFromAccount())
                .toAccount(req.getToAccount())
                .amount(req.getAmount())
                .status("PENDING")
                .createdAt(Instant.now())
                .build();
        txRepo.save(tx);
        log.info("Created PENDING transaction {}", tx.getId());

        // Insert outbox row atomically with the transaction
        try {
            String payload = String.format(
                    "{\"transactionId\":\"%s\",\"fromAccount\":\"%s\",\"toAccount\":\"%s\",\"amount\":%s}",
                    tx.getId().toString(),
                    tx.getFromAccount().toString(),
                    tx.getToAccount().toString(),
                    tx.getAmount().toPlainString()
            );
            outboxRepo.insertOutbox("transaction", tx.getId(), "TransactionCreated", payload);
            log.info("Inserted outbox row for transaction {}", tx.getId());
        } catch (Exception e) {
            // defensive: log but do not fail the transfer creation by default
            log.error("Failed to insert outbox row for tx {}: {}", tx.getId(), e.getMessage(), e);
            // Option: rethrow here to fail whole transaction if you prefer
            // throw new RuntimeException("Outbox insert failed", e);
        }

        boolean ledgerWritten = false;
        boolean debitDone = false;
        boolean creditDone = false;

        try {
            // 3) Check balance (simple read; production should prefer atomic debit at Account)
            String balUrl = accountUrl + "/accounts/" + req.getFromAccount() + "/balance";
            BigDecimal bal = rest.getForObject(balUrl, BigDecimal.class);
            if (bal == null || bal.compareTo(req.getAmount()) < 0) {
                tx.setStatus("FAILED");
                txRepo.save(tx);
                throw new IllegalStateException("INSUFFICIENT_FUNDS");
            }

            // 4) Write ledger entries
            Map<String,Object> ledgerPayload = Map.of(
                    "transactionId", tx.getId(),
                    "entries", List.of(
                            Map.of("accountId", req.getFromAccount(), "amount", req.getAmount(), "type", "DEBIT"),
                            Map.of("accountId", req.getToAccount(),   "amount", req.getAmount(), "type", "CREDIT")
                    )
            );
            rest.postForObject(ledgerUrl + "/ledger/entries", ledgerPayload, Object.class);
            ledgerWritten = true;
            log.info("Ledger entries written for tx {}", tx.getId());

            // 5) Debit fromAccount
            Map<String, Object> debitReq = Map.of("transactionId", tx.getId(), "amount", req.getAmount());
            rest.postForObject(accountUrl + "/accounts/" + req.getFromAccount() + "/debit", debitReq, Object.class);
            debitDone = true;
            log.info("Debited fromAccount {} for tx {}", req.getFromAccount(), tx.getId());

            // 6) Credit toAccount
            Map<String, Object> creditReq = Map.of("transactionId", tx.getId(), "amount", req.getAmount());
            rest.postForObject(accountUrl + "/accounts/" + req.getToAccount() + "/credit", creditReq, Object.class);
            creditDone = true;
            log.info("Credited toAccount {} for tx {}", req.getToAccount(), tx.getId());

            // 7) Success — mark transaction SUCCESS
            tx.setStatus("SUCCESS");
            txRepo.save(tx);

            // 8) Emit event to notification (best-effort)
            try {
                Map<String,Object> event = Map.of(
                        "type", "TRANSFER_COMPLETED",
                        "transactionId", tx.getId(),
                        "fromAccount", req.getFromAccount(),
                        "toAccount", req.getToAccount(),
                        "amount", req.getAmount(),
                        "occurredAt", Instant.now()
                );
                rest.postForObject(notificationUrl + "/events", event, Object.class);
            } catch (Exception ex) {
                log.warn("Failed to send notification event for tx {}: {}", tx.getId(), ex.getMessage());
            }

            return tx;

        } catch (RestClientException | IllegalStateException ex) {
            log.error("Transfer failed for tx {}: {}", tx.getId(), ex.getMessage());

            // Compensation logic for partial failures
            try {
                // If debit succeeded but credit failed — try to revert debit (credit back)
                if (debitDone && !creditDone) {
                    UUID compTxId = UUID.randomUUID();
                    // 1) credit back the fromAccount to revert balance
                    Map<String, Object> compCreditReq = Map.of("transactionId", compTxId, "amount", req.getAmount());
                    try {
                        rest.postForObject(accountUrl + "/accounts/" + req.getFromAccount() + "/credit", compCreditReq, Object.class);
                        log.info("Compensating credit back to fromAccount {} with compTx {}", req.getFromAccount(), compTxId);
                    } catch (Exception inner) {
                        log.error("Compensation account credit failed for tx {}: {}", compTxId, inner.getMessage());
                    }

                    // 2) Write reversing ledger entries to reflect compensation
                    Map<String,Object> revertLedger = Map.of(
                            "transactionId", compTxId,
                            "entries", List.of(
                                    Map.of("accountId", req.getFromAccount(), "amount", req.getAmount(), "type", "CREDIT"),
                                    Map.of("accountId", req.getToAccount(),   "amount", req.getAmount(), "type", "DEBIT")
                            )
                    );
                    try {
                        rest.postForObject(ledgerUrl + "/ledger/entries", revertLedger, Object.class);
                        log.info("Wrote reversing ledger entries for compTx {}", compTxId);
                    } catch (Exception inner) {
                        log.error("Compensation ledger write failed for compTx {}: {}", compTxId, inner.getMessage());
                    }
                } else if (!debitDone && ledgerWritten) {
                    // If ledger was written but no account updates, write reversing ledger to keep ledger coherent
                    UUID compTxId = UUID.randomUUID();
                    Map<String,Object> revertLedger = Map.of(
                            "transactionId", compTxId,
                            "entries", List.of(
                                    Map.of("accountId", req.getFromAccount(), "amount", req.getAmount(), "type", "CREDIT"),
                                    Map.of("accountId", req.getToAccount(),   "amount", req.getAmount(), "type", "DEBIT")
                            )
                    );
                    try {
                        rest.postForObject(ledgerUrl + "/ledger/entries", revertLedger, Object.class);
                        log.info("Wrote reversing ledger entries for compTx {}", compTxId);
                    } catch (Exception inner) {
                        log.error("Compensation ledger write failed for compTx {}: {}", compTxId, inner.getMessage());
                    }
                }
            } catch (Exception compEx) {
                log.error("Compensation flow raised an exception: {}", compEx.getMessage());
            }

            // Mark transaction as FAILED
            tx.setStatus("FAILED");
            txRepo.save(tx);
            // rethrow as runtime so controller can map to 409/500 as needed
            throw new RuntimeException(ex.getMessage(), ex);
        }
    }

    public Optional<TransactionRecord> findByIdempotencyKey(String key) {
        return txRepo.findByIdempotencyKey(key);
    }

    public Optional<TransactionRecord> findById(UUID id) {
        return txRepo.findById(id);
    }
}
