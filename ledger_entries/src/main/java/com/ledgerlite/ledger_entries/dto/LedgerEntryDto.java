//dto/LedgerEntryDto
package com.ledgerlite.ledger_entries.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
public class LedgerEntryDto {
    private UUID transactionId;

    @NotEmpty(message = "Entries cannot be empty")
    private List<Entry> entries;

    @Data
    public static class Entry {
        @NotNull
        private UUID accountId;

        @NotNull
        @DecimalMin(value = "0.01", message = "amount must be > 0")
        private BigDecimal amount;

        @NotNull
        private String type; // DEBIT | CREDIT
    }
}
