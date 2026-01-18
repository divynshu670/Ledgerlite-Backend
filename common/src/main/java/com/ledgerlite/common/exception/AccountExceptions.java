package com.ledgerlite.common.exception;

import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Account domain exceptions
 */
public class AccountNotFoundException extends BusinessException {
    public AccountNotFoundException(UUID accountId) {
        super("ACCOUNT_NOT_FOUND",
              "Account not found: " + accountId,
              HttpStatus.NOT_FOUND);
        withDetail("accountId", accountId);
    }
}

class InsufficientFundsException extends BusinessException {
    public InsufficientFundsException(UUID accountId, BigDecimal available, BigDecimal requested) {
        super("INSUFFICIENT_FUNDS",
              String.format("Insufficient funds in account %s: available=%s, requested=%s",
                  accountId, available, requested),
              HttpStatus.CONFLICT);
        withDetail("accountId", accountId);
        withDetail("availableBalance", available);
        withDetail("requestedAmount", requested);
    }
}

class AccountNotActiveException extends BusinessException {
    public AccountNotActiveException(UUID accountId, String currentStatus) {
        super("ACCOUNT_NOT_ACTIVE",
              "Account is not active: " + accountId + " (status: " + currentStatus + ")",
              HttpStatus.CONFLICT);
        withDetail("accountId", accountId);
        withDetail("currentStatus", currentStatus);
    }
}

class AccountAlreadyExistsException extends BusinessException {
    public AccountAlreadyExistsException(String identifier) {
        super("ACCOUNT_ALREADY_EXISTS",
              "Account already exists: " + identifier,
              HttpStatus.CONFLICT);
        withDetail("identifier", identifier);
    }
}
