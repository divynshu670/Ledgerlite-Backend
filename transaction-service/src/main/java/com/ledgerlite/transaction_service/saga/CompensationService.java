package com.ledgerlite.transaction_service.saga;

import com.ledgerlite.transaction_service.client.AccountClient;
import com.ledgerlite.transaction_service.client.LedgerClient;
import com.ledgerlite.transaction_service.entity.TransactionRecord;
import com.ledgerlite.transaction_service.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Dedicated service for handling saga compensation with retry logic.
 * Ensures eventual consistency through automated compensation retries.
 */
@Service
public class CompensationService {

    private static final Logger log = LoggerFactory.getLogger(CompensationService.class);

    private final TransactionRepository txRepo;
    private final AccountClient accountClient;
    private final LedgerClient ledgerClient;

    public CompensationService(TransactionRepository txRepo,
                               AccountClient accountClient,
                               LedgerClient ledgerClient) {
        this.txRepo = txRepo;
        this.accountClient = accountClient;
        this.ledgerClient = ledgerClient;
    }

    /**
     * Compensate a failed transaction with retry logic.
     * Retries up to 3 times with exponential backoff.
     */
    @Retryable(
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2.0),
        retryFor = {Exception.class}
    )
    @Transactional
    public void compensateTransaction(UUID transactionId, 
                                     UUID fromAccount, 
                                     UUID toAccount, 
                                     BigDecimal amount,
                                     boolean debitDone,
                                     boolean creditDone,
                                     boolean ledgerWritten) {
        
        log.info("Starting compensation for transaction {}", transactionId);
        StringBuilder compensationLog = new StringBuilder();
        UUID compTxId = UUID.randomUUID();

        try {
            // If debit succeeded but credit failed — revert debit
            if (debitDone && !creditDone) {
                compensationLog.append(String.format("Reverting debit for tx %s; ", transactionId));
                
                // Credit back the fromAccount to restore balance
                accountClient.credit(fromAccount, compTxId, amount);
                log.info("Compensating: credited back {} to account {}", amount, fromAccount);
                compensationLog.append(String.format("Credited %s back to %s; ", amount, fromAccount));

                // Write reversing ledger entries
                ledgerClient.writeReversingEntries(compTxId, fromAccount, toAccount, amount);
                log.info("Compensating: wrote reversing ledger entries for compTx {}", compTxId);
                compensationLog.append("Reversing ledger written; ");
                
            } else if (!debitDone && ledgerWritten) {
                // If only ledger was written, reverse the ledger entries
                compensationLog.append(String.format("Reversing ledger for tx %s; ", transactionId));
                
                ledgerClient.writeReversingEntries(compTxId, fromAccount, toAccount, amount);
                log.info("Compensating: wrote reversing ledger entries for compTx {}", compTxId);
                compensationLog.append("Reversing ledger written; ");
            }

            // Update transaction with compensation details
            TransactionRecord tx = txRepo.findById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));
            
            tx.setSagaState(SagaState.COMPENSATED.name());
            tx.setCompensationDetails(compensationLog.toString());
            tx.setLastUpdated(Instant.now());
            txRepo.save(tx);
            
            log.info("Compensation completed successfully for transaction {}", transactionId);

        } catch (Exception ex) {
            log.error("Compensation failed for transaction {}: {}", transactionId, ex.getMessage());
            compensationLog.append(String.format("Compensation failed: %s", ex.getMessage()));
            
            // Update transaction to FAILED state
            txRepo.findById(transactionId).ifPresent(tx -> {
                tx.setSagaState(SagaState.FAILED.name());
                tx.setCompensationDetails(compensationLog.toString());
                tx.setLastUpdated(Instant.now());
                txRepo.save(tx);
            });
            
            // Rethrow to trigger retry
            throw ex;
        }
    }

    /**
     * Async method to retry stuck compensations.
     * Can be scheduled to run periodically.
     */
    @Async
    public void retryPendingCompensations() {
        log.info("Starting retry of pending compensations");
        
        // Find all transactions in COMPENSATING state
        List<TransactionRecord> pendingCompensations = txRepo.findBySagaState(SagaState.COMPENSATING.name());
        
        log.info("Found {} transactions in COMPENSATING state", pendingCompensations.size());
        
        for (TransactionRecord tx : pendingCompensations) {
            try {
                log.info("Retrying compensation for transaction {}", tx.getId());
                
                // Determine which operations were completed based on saga state
                boolean ledgerWritten = !SagaState.PENDING.name().equals(tx.getSagaState());
                boolean debitDone = SagaState.ACCOUNT_DEBITED.name().equals(tx.getSagaState()) 
                                 || SagaState.ACCOUNT_CREDITED.name().equals(tx.getSagaState());
                boolean creditDone = SagaState.ACCOUNT_CREDITED.name().equals(tx.getSagaState());
                
                compensateTransaction(tx.getId(), 
                                    tx.getFromAccount(), 
                                    tx.getToAccount(), 
                                    tx.getAmount(),
                                    debitDone,
                                    creditDone,
                                    ledgerWritten);
                
            } catch (Exception ex) {
                log.error("Failed to retry compensation for transaction {}: {}", 
                         tx.getId(), ex.getMessage());
                // Continue with next transaction
            }
        }
        
        log.info("Finished retrying pending compensations");
    }
}
