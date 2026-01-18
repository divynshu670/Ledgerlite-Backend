package com.ledgerlite.common.exception;

import org.springframework.http.HttpStatus;
import java.util.UUID;

/**
 * Transaction domain exceptions
 */
public class TransactionNotFoundException extends BusinessException {
    public TransactionNotFoundException(UUID transactionId) {
        super("TRANSACTION_NOT_FOUND",
              "Transaction not found: " + transactionId,
              HttpStatus.NOT_FOUND);
        withDetail("transactionId", transactionId);
    }
}

class DuplicateIdempotencyKeyException extends BusinessException {
    public DuplicateIdempotencyKeyException(String idempotencyKey, UUID existingTransactionId) {
        super("DUPLICATE_IDEMPOTENCY_KEY",
              "Idempotency key already used: " + idempotencyKey,
              HttpStatus.CONFLICT);
        withDetail("idempotencyKey", idempotencyKey);
        withDetail("existingTransactionId", existingTransactionId);
    }
}

class TransactionFailedException extends BusinessException {
    public TransactionFailedException(UUID transactionId, String reason) {
        super("TRANSACTION_FAILED",
              "Transaction failed: " + transactionId + ". Reason: " + reason,
              HttpStatus.CONFLICT);
        withDetail("transactionId", transactionId);
        withDetail("reason", reason);
    }
}

class InvalidTransferException extends BusinessException {
    public InvalidTransferException(String reason) {
        super("INVALID_TRANSFER",
              "Invalid transfer: " + reason,
              HttpStatus.BAD_REQUEST);
        withDetail("reason", reason);
    }
}
