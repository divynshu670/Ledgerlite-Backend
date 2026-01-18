package com.ledgerlite.common.exception;

import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Ledger domain exceptions
 */
public class LedgerEntriesNotBalancedException extends BusinessException {
    public LedgerEntriesNotBalancedException(BigDecimal expected, BigDecimal actual) {
        super("LEDGER_NOT_BALANCED",
              String.format("Ledger entries must sum to %s, but got %s", expected, actual),
              HttpStatus.BAD_REQUEST);
        withDetail("expectedSum", expected);
        withDetail("actualSum", actual);
    }
}

class LedgerEntryNotFoundException extends BusinessException {
    public LedgerEntryNotFoundException(UUID entryId) {
        super("LEDGER_ENTRY_NOT_FOUND",
              "Ledger entry not found: " + entryId,
              HttpStatus.NOT_FOUND);
        withDetail("entryId", entryId);
    }
}

class InvalidLedgerEntryTypeException extends BusinessException {
    public InvalidLedgerEntryTypeException(String invalidType) {
        super("INVALID_LEDGER_ENTRY_TYPE",
              "Invalid ledger entry type: " + invalidType + ". Must be DEBIT or CREDIT.",
              HttpStatus.BAD_REQUEST);
        withDetail("invalidType", invalidType);
    }
}
