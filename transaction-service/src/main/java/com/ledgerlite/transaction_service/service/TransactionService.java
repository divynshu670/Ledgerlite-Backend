// service//TransactionService
package com.ledgerlite.transaction_service.service;

import com.ledgerlite.common.metrics.MetricsConfig;
import com.ledgerlite.transaction_service.saga.SagaState;
import com.ledgerlite.transaction_service.client.AccountClient;
import com.ledgerlite.transaction_service.client.LedgerClient;
import com.ledgerlite.transaction_service.client.NotificationClient;
import com.ledgerlite.transaction_service.dto.TransferRequest;
import com.ledgerlite.transaction_service.entity.TransactionRecord;
import com.ledgerlite.transaction_service.repository.TransactionRepository;
import com.ledgerlite.transaction_service.outbox.OutboxRepository;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class TransactionService {

    private final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository txRepo;
    private final AccountClient accountClient;
    private final LedgerClient ledgerClient;
    private final NotificationClient notificationClient;
    private final OutboxRepository outboxRepo;
    private final MeterRegistry meterRegistry;

    // Metrics
    private final Counter transferSuccessCounter;
    private final Counter transferFailureCounter;
    private final Counter compensationCounter;
    private final Timer transferTimer;

    // Constructor: note OutboxRepository and MeterRegistry are injected
    public TransactionService(TransactionRepository txRepo,
                              AccountClient accountClient,
                              LedgerClient ledgerClient,
                              NotificationClient notificationClient,
                              OutboxRepository outboxRepo,
                              MeterRegistry meterRegistry) {
        this.txRepo = txRepo;
        this.accountClient = accountClient;
        this.ledgerClient = ledgerClient;
        this.notificationClient = notificationClient;
        this.outboxRepo = outboxRepo;
        this.meterRegistry = meterRegistry;
        
        // Initialize metrics
        this.transferSuccessCounter = Counter.builder(MetricsConfig.MetricNames.TRANSFER_SUCCESS)
            .description("Number of successful transfers")
            .register(meterRegistry);
        this.transferFailureCounter = Counter.builder(MetricsConfig.MetricNames.TRANSFER_FAILURE)
            .description("Number of failed transfers")
            .register(meterRegistry);
        this.compensationCounter = Counter.builder(MetricsConfig.MetricNames.COMPENSATION_EXECUTED)
            .description("Number of compensation executions")
            .register(meterRegistry);
        this.transferTimer = Timer.builder(MetricsConfig.MetricNames.TRANSFER_DURATION)
            .description("Duration of transfer operations")
            .register(meterRegistry);
    }

    /**
     * Orchestrates a transfer. Implements idempotency, ledger write, account updates,
     * compensation on partial failures and emits a notification on success.
     */
    @Transactional
    @Timed(value = "transfer.duration", description = "Time taken to execute transfer")
    public TransactionRecord transfer(TransferRequest req) {
        return transferTimer.record(() -> {
            // Business validation
        if (req.getFromAccount().equals(req.getToAccount())) {
            throw new IllegalArgumentException(
                "Self-transfer not allowed: fromAccount and toAccount cannot be the same"
            );
        }
        
        if (req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Transfer amount must be greater than zero"
            );
        }
        
        if (req.getAmount().compareTo(new BigDecimal("1000000")) > 0) { // Max 1M per transfer
            throw new IllegalArgumentException(
                "Transfer amount exceeds maximum allowed: " + req.getAmount()
            );
        }
        
        // 1) Idempotency: return existing if idempotencyKey found
        if (req.getIdempotencyKey() != null) {
            Optional<TransactionRecord> existing = txRepo.findByIdempotencyKey(req.getIdempotencyKey());
            if (existing.isPresent()) {
                log.info("Idempotent request found for key={}, returning existing tx {}", req.getIdempotencyKey(), existing.get().getId());
                return existing.get();
            }
        }

        // 2) Create PENDING transaction with saga state
        TransactionRecord tx = TransactionRecord.builder()
                .id(UUID.randomUUID())
                .idempotencyKey(req.getIdempotencyKey())
                .fromAccount(req.getFromAccount())
                .toAccount(req.getToAccount())
                .amount(req.getAmount())
                .status("PENDING")
                .sagaState(SagaState.PENDING.name())
                .createdAt(Instant.now())
                .lastUpdated(Instant.now())
                .build();
        txRepo.save(tx);
        log.info("Created PENDING transaction {} with saga state {}", tx.getId(), tx.getSagaState());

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
            // Write ledger entries first (idempotent)
            ledgerClient.writeTransferEntries(tx.getId(), req.getFromAccount(), req.getToAccount(), req.getAmount());
            ledgerWritten = true;
            
            // Update saga state to LEDGER_WRITTEN
            updateSagaState(tx, SagaState.LEDGER_WRITTEN);
            log.info("Ledger entries written for tx {}, saga state: {}", tx.getId(), tx.getSagaState());

            // Debit fromAccount (atomic check-and-debit prevents TOCTOU race)
            accountClient.debit(req.getFromAccount(), tx.getId(), req.getAmount());
            debitDone = true;
            
            // Update saga state to ACCOUNT_DEBITED
            updateSagaState(tx, SagaState.ACCOUNT_DEBITED);
            log.info("Debited fromAccount {} for tx {}, saga state: {}", req.getFromAccount(), tx.getId(), tx.getSagaState());

            // Credit toAccount
            accountClient.credit(req.getToAccount(), tx.getId(), req.getAmount());
            creditDone = true;
            
            // Update saga state to ACCOUNT_CREDITED
            updateSagaState(tx, SagaState.ACCOUNT_CREDITED);
            log.info("Credited toAccount {} for tx {}, saga state: {}", req.getToAccount(), tx.getId(), tx.getSagaState());

            // 7) Success — mark transaction SUCCESS and saga COMPLETED
            tx.setStatus("SUCCESS");
            updateSagaState(tx, SagaState.COMPLETED);
            txRepo.save(tx);
            
            // Record success metric
            transferSuccessCounter.increment();
            recordSagaStateTransition(SagaState.COMPLETED);

            // 8) Emit event to notification (best-effort)
            try {
                notificationClient.sendTransferCompleted(tx.getId(), req.getFromAccount(), req.getToAccount(), req.getAmount(), Instant.now());
            } catch (Exception ex) {
                log.warn("Failed to send notification event for tx {}: {}", tx.getId(), ex.getMessage());
            }

            return tx;

        } catch (RestClientException | IllegalStateException ex) {
            log.error("Transfer failed for tx {}: {}", tx.getId(), ex.getMessage());
            
            // Record failure metric
            transferFailureCounter.increment();

            // Mark saga as COMPENSATING
            updateSagaState(tx, SagaState.COMPENSATING);
            String compensationLog = "";
            
            // Record compensation metric
            compensationCounter.increment();

            // Compensation logic for partial failures
            try {
                // If debit succeeded but credit failed — try to revert debit (credit back)
                if (debitDone && !creditDone) {
                    UUID compTxId = UUID.randomUUID();
                    compensationLog += String.format("Compensating debit for tx %s; ", tx.getId());
                    
                    // 1) credit back the fromAccount to revert balance
                    try {
                        accountClient.credit(req.getFromAccount(), compTxId, req.getAmount());
                        log.info("Compensating credit back to fromAccount {} with compTx {}", req.getFromAccount(), compTxId);
                        compensationLog += String.format("Credited back %s to account %s; ", req.getAmount(), req.getFromAccount());
                    } catch (Exception inner) {
                        log.error("Compensation account credit failed for tx {}: {}", compTxId, inner.getMessage());
                        compensationLog += String.format("Failed to credit back: %s; ", inner.getMessage());
                    }

                    // 2) Write reversing ledger entries to reflect compensation
                    try {
                        ledgerClient.writeReversingEntries(compTxId, req.getFromAccount(), req.getToAccount(), req.getAmount());
                        log.info("Wrote reversing ledger entries for compTx {}", compTxId);
                        compensationLog += "Reversing ledger entries written; ";
                    } catch (Exception inner) {
                        log.error("Compensation ledger write failed for compTx {}: {}", compTxId, inner.getMessage());
                        compensationLog += String.format("Failed reversing ledger: %s; ", inner.getMessage());
                    }
                } else if (!debitDone && ledgerWritten) {
                    // If ledger was written but no account updates, write reversing ledger to keep ledger coherent
                    UUID compTxId = UUID.randomUUID();
                    compensationLog += String.format("Reversing ledger for tx %s; ", tx.getId());
                    
                    try {
                        ledgerClient.writeReversingEntries(compTxId, req.getFromAccount(), req.getToAccount(), req.getAmount());
                        log.info("Wrote reversing ledger entries for compTx {}", compTxId);
                        compensationLog += "Reversing ledger entries written; ";
                    } catch (Exception inner) {
                        log.error("Compensation ledger write failed for compTx {}: {}", compTxId, inner.getMessage());
                        compensationLog += String.format("Failed reversing ledger: %s; ", inner.getMessage());
                    }
                }
                
                // Mark saga as COMPENSATED if compensation succeeded
                tx.setCompensationDetails(compensationLog);
                updateSagaState(tx, SagaState.COMPENSATED);
                
            } catch (Exception compEx) {
                log.error("Compensation flow raised an exception: {}", compEx.getMessage());
                compensationLog += String.format("Compensation exception: %s", compEx.getMessage());
                tx.setCompensationDetails(compensationLog);
                updateSagaState(tx, SagaState.FAILED);
            }

            // Mark transaction as FAILED
            tx.setStatus("FAILED");
            txRepo.save(tx);
            // rethrow as runtime so controller can map to 409/500 as needed
            throw new RuntimeException(ex.getMessage(), ex);
        }
        });
    }

    public Optional<TransactionRecord> findByIdempotencyKey(String key) {
        return txRepo.findByIdempotencyKey(key);
    }

    public Optional<TransactionRecord> findById(UUID id) {
        return txRepo.findById(id);
    }
    
    /**
     * Update saga state and timestamp for transaction
     */
    private void updateSagaState(TransactionRecord tx, SagaState newState) {
        tx.setSagaState(newState.name());
        tx.setLastUpdated(Instant.now());
        txRepo.save(tx);
        recordSagaStateTransition(newState);
    }
    
    /**
     * Record saga state transition metric
     */
    private void recordSagaStateTransition(SagaState state) {
        Counter.builder(MetricsConfig.MetricNames.SAGA_STATE_TRANSITION)
            .tag("state", state.name())
            .description("Saga state transitions")
            .register(meterRegistry)
            .increment();
    }
}
