package com.ledgerlite.transaction_service.saga;

/**
 * Saga states for tracking distributed transaction progress.
 * Each state represents a checkpoint in the transaction flow.
 */
public enum SagaState {
    /**
     * Initial state - transaction created but not started
     */
    PENDING,
    
    /**
     * Ledger entries have been written
     */
    LEDGER_WRITTEN,
    
    /**
     * Source account has been debited
     */
    ACCOUNT_DEBITED,
    
    /**
     * Destination account has been credited
     */
    ACCOUNT_CREDITED,
    
    /**
     * All operations completed successfully
     */
    COMPLETED,
    
    /**
     * Compensation actions are being executed
     */
    COMPENSATING,
    
    /**
     * Compensation completed, transaction rolled back
     */
    COMPENSATED,
    
    /**
     * Transaction failed and could not be compensated
     */
    FAILED
}
